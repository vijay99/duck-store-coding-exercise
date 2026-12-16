package com.digitalharbor.duckstore.warehouse;

import com.digitalharbor.duckstore.api.dto.WarehouseDtos.*;
import com.digitalharbor.duckstore.common.*;
import com.digitalharbor.duckstore.domain.Duck;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
public class WarehouseService implements WarehouseOperations {
    private static final Logger log = LoggerFactory.getLogger(WarehouseService.class);
    private static final int DEFAULT_PAGE_SIZE = 20;
    private static final int MAX_PAGE_SIZE = 100;

    private final DuckRepository duckRepository;
    private final IdempotencyRepository idempotencyRepository;
    private final ObjectMapper objectMapper;

    public WarehouseService(DuckRepository duckRepository, IdempotencyRepository idempotencyRepository,
                            ObjectMapper objectMapper) {
        this.duckRepository = duckRepository;
        this.idempotencyRepository = idempotencyRepository;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<DuckResponse> list(int page, int size) {
        if (page < 0) throw new IllegalArgumentException("Page index must be zero or greater");
        if (size < 1 || size > MAX_PAGE_SIZE) {
            throw new IllegalArgumentException("Page size must be between 1 and " + MAX_PAGE_SIZE);
        }
        Pageable pageable = PageRequest.of(page, Math.min(size, MAX_PAGE_SIZE),
                Sort.by(Sort.Order.asc("quantity"), Sort.Order.asc("id")));
        Page<Duck> result = duckRepository.findByDeletedFalse(pageable);
        return new PageResponse<>(result.map(this::toResponse).getContent(), result.getNumber(),
                result.getSize(), result.getTotalElements(), result.getTotalPages(),
                result.isFirst(), result.isLast());
    }

    @Override
    @Transactional
    public DuckResponse add(AddDuckRequest request, String idempotencyKey) {
        if (idempotencyKey == null || idempotencyKey.isBlank()) {
            return mergeAndRead(request);
        }
        if (idempotencyKey.length() > 128) {
            throw new IllegalArgumentException("Idempotency-Key must not exceed 128 characters");
        }
        String requestHash = hashRequest(request);
        idempotencyRepository.insertIfAbsent(idempotencyKey, requestHash);
        IdempotencyRecord record = idempotencyRepository.findLockedByKey(idempotencyKey)
                .orElseThrow(() -> new IllegalStateException("Unable to establish idempotency record"));
        if (!record.getRequestHash().equals(requestHash)) {
            throw new IdempotencyConflictException("This Idempotency-Key was already used with a different request");
        }
        if (record.getResponseJson() != null) {
            try {
                log.info("Returning previously completed idempotent add; idempotencyKey={}", idempotencyKey);
                return objectMapper.readValue(record.getResponseJson(), DuckResponse.class);
            } catch (JsonProcessingException exception) {
                throw new IllegalStateException("Stored idempotency response cannot be read", exception);
            }
        }
        DuckResponse response = mergeAndRead(request);
        try {
            record.complete(objectMapper.writeValueAsString(response));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Unable to store idempotency response", exception);
        }
        return response;
    }

    private DuckResponse mergeAndRead(AddDuckRequest request) {
        duckRepository.atomicMerge(request.color().name(), request.size().name(),
                request.price(), request.quantity());
        Duck duck = duckRepository.findByColorAndSizeAndPrice(request.color(), request.size(), request.price())
                .orElseThrow(() -> new IllegalStateException("Merged duck could not be read back"));
        log.info("Warehouse stock merged; duckId={}, color={}, size={}, quantity={}",
                duck.getId(), duck.getColor(), duck.getSize(), duck.getQuantity());
        return toResponse(duck);
    }

    @Override
    @Transactional
    public DuckResponse edit(UUID id, EditDuckRequest request) {
        Duck duck = duckRepository.findById(id)
                .filter(existing -> !existing.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Duck not found: " + id));
        duck.updateCommercials(request.price(), request.quantity());
        try {
            Duck updated = duckRepository.saveAndFlush(duck);
            log.info("Warehouse duck updated; duckId={}", updated.getId());
            return toResponse(updated);
        } catch (DataIntegrityViolationException exception) {
            throw new DuckVariantConflictException(
                    "Another duck already exists with the same color, size and price");
        }
    }

    @Override
    @Transactional
    public void delete(UUID id) {
        Duck duck = duckRepository.findById(id)
                .filter(existing -> !existing.isDeleted())
                .orElseThrow(() -> new ResourceNotFoundException("Duck not found: " + id));
        duck.softDelete();
        log.info("Warehouse duck soft-deleted; duckId={}", id);
    }

    private DuckResponse toResponse(Duck duck) {
        return new DuckResponse(duck.getId(), duck.getColor(), duck.getSize(), duck.getPrice(), duck.getQuantity());
    }

    private String hashRequest(AddDuckRequest request) {
        String canonical = request.color().name() + "|" + request.size().name() + "|" +
                request.price().stripTrailingZeros().toPlainString() + "|" + request.quantity();
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                    .digest(canonical.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available", exception);
        }
    }
}
