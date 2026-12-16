package com.digitalharbor.duckstore.warehouse;

import com.digitalharbor.duckstore.api.dto.WarehouseDtos.AddDuckRequest;
import com.digitalharbor.duckstore.api.dto.WarehouseDtos.EditDuckRequest;
import com.digitalharbor.duckstore.common.DuckVariantConflictException;
import com.digitalharbor.duckstore.domain.Color;
import com.digitalharbor.duckstore.domain.Duck;
import com.digitalharbor.duckstore.domain.Size;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.dao.DataIntegrityViolationException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;
import java.util.Optional;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class WarehouseServiceTest {
    @Mock private DuckRepository duckRepository;
    @Mock private IdempotencyRepository idempotencyRepository;
    private WarehouseService warehouseService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private Duck existingDuck;

    @BeforeEach
    void setUp() {
        warehouseService = new WarehouseService(duckRepository, idempotencyRepository, objectMapper);
        existingDuck = new Duck(Color.Red, Size.Large, new BigDecimal("12.50"), 15);
    }

    @Test
    void addUsesAtomicMergeAndReadsMergedRow() {
        AddDuckRequest request = new AddDuckRequest(Color.Red, Size.Large, new BigDecimal("12.50"), 5);
        when(duckRepository.findByColorAndSizeAndPrice(Color.Red, Size.Large, request.price()))
                .thenReturn(Optional.of(existingDuck));

        var response = warehouseService.add(request, null);

        assertEquals(Color.Red, response.color());
        assertEquals(15, response.quantity());
        verify(duckRepository).atomicMerge("Red", "Large", request.price(), 5);
    }

    @Test
    void repeatingSameIdempotencyKeyDoesNotMergeTwice() throws Exception {
        AddDuckRequest request = new AddDuckRequest(Color.Red, Size.Large, new BigDecimal("12.50"), 5);
        String requestHash = hash(request);
        IdempotencyRecord record = mock(IdempotencyRecord.class);
        when(record.getRequestHash()).thenReturn(requestHash);
        when(record.getResponseJson()).thenReturn(null,
                objectMapper.writeValueAsString(new com.digitalharbor.duckstore.api.dto.WarehouseDtos.DuckResponse(
                        null, Color.Red, Size.Large,
                        new BigDecimal("12.50"), 15)));
        when(idempotencyRepository.findLockedByKey("retry-key")).thenReturn(Optional.of(record));
        when(duckRepository.findByColorAndSizeAndPrice(Color.Red, Size.Large, request.price()))
                .thenReturn(Optional.of(existingDuck));

        var firstResponse = warehouseService.add(request, "retry-key");
        var retryResponse = warehouseService.add(request, "retry-key");

        assertEquals(firstResponse, retryResponse);
        verify(duckRepository, times(1)).atomicMerge("Red", "Large", request.price(), 5);
        verify(record).complete(anyString());
    }

    @Test
    void reusingIdempotencyKeyWithDifferentPayloadIsConflict() {
        AddDuckRequest request = new AddDuckRequest(Color.Red, Size.Large, new BigDecimal("12.50"), 5);
        IdempotencyRecord record = mock(IdempotencyRecord.class);
        when(record.getRequestHash()).thenReturn("different-request-hash");
        when(idempotencyRepository.findLockedByKey("retry-key")).thenReturn(Optional.of(record));

        assertThrows(com.digitalharbor.duckstore.common.IdempotencyConflictException.class,
                () -> warehouseService.add(request, "retry-key"));
        verify(duckRepository, never()).atomicMerge(anyString(), anyString(), any(), anyInt());
    }

    @Test
    void editingIntoExistingNaturalKeyReturnsConflict() {
        UUID id = UUID.randomUUID();
        when(duckRepository.findById(id)).thenReturn(Optional.of(existingDuck));
        when(duckRepository.saveAndFlush(existingDuck)).thenThrow(new DataIntegrityViolationException("duplicate"));

        assertThrows(DuckVariantConflictException.class,
                () -> warehouseService.edit(id, new EditDuckRequest(new BigDecimal("20.00"), 4)));
    }

    @Test
    void deleteIsLogical() {
        UUID id = UUID.randomUUID();
        when(duckRepository.findById(id)).thenReturn(Optional.of(existingDuck));
        warehouseService.delete(id);
        assertTrue(existingDuck.isDeleted());
        verify(duckRepository, never()).delete(any());
    }

    private String hash(AddDuckRequest request) throws Exception {
        String canonical = request.color().name() + "|" + request.size().name() + "|" +
                request.price().stripTrailingZeros().toPlainString() + "|" + request.quantity();
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256")
                .digest(canonical.getBytes(StandardCharsets.UTF_8)));
    }
}
