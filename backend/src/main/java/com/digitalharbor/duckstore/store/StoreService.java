package com.digitalharbor.duckstore.store;

import com.digitalharbor.duckstore.api.dto.StoreDtos.*;
import com.digitalharbor.duckstore.common.ResourceNotFoundException;
import com.digitalharbor.duckstore.domain.Duck;
import com.digitalharbor.duckstore.store.packaging.PackagingStrategy;
import com.digitalharbor.duckstore.store.pricing.PricingCalculator;
import com.digitalharbor.duckstore.warehouse.DuckRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class StoreService implements StoreQuoteOperations {
    private static final Logger log = LoggerFactory.getLogger(StoreService.class);
    private final DuckRepository duckRepository;
    private final PackagingStrategy packagingStrategy;
    private final PricingCalculator pricingCalculator;

    public StoreService(DuckRepository duckRepository, PackagingStrategy packagingStrategy,
                        PricingCalculator pricingCalculator) {
        this.duckRepository = duckRepository;
        this.packagingStrategy = packagingStrategy;
        this.pricingCalculator = pricingCalculator;
    }

    @Override
    @Transactional(readOnly = true)
    public QuoteResponse quote(QuoteRequest request) {
        Duck selectedDuck = duckRepository.findFirstByColorAndSizeAndDeletedFalseOrderByPriceAsc(
                        request.color(), request.size())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "No active warehouse duck found for color " + request.color() + " and size " + request.size()));
        var packageType = packagingStrategy.packageFor(request.size());
        var protections = packagingStrategy.protectionsFor(request.size(), request.shippingMode());
        QuoteResponse quote = pricingCalculator.calculate(selectedDuck, request, packageType, protections);
        log.info("Store quote calculated; warehouseDuckId={}, quantity={}, shippingMode={}, total={}",
                selectedDuck.getId(), request.quantity(), request.shippingMode(), quote.total());
        return quote;
    }
}
