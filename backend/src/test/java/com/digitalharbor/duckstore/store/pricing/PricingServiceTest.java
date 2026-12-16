package com.digitalharbor.duckstore.store.pricing;

import com.digitalharbor.duckstore.api.dto.StoreDtos.*;
import com.digitalharbor.duckstore.domain.*;
import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;

class PricingServiceTest {
    private final PricingService pricingService = new PricingService(new DefaultCountrySurchargePolicy());
    private final Duck duck = new Duck(Color.Red, Size.Large, new BigDecimal("10.00"), 500);

    @Test void quantity100DoesNotReceiveBulkDiscountBut101Does() {
        var atThreshold = quote(100, "India", ShippingMode.Sea, PackageType.Wood);
        var aboveThreshold = quote(101, "India", ShippingMode.Sea, PackageType.Wood);
        assertFalse(atThreshold.breakdown().stream().anyMatch(line -> line.description().startsWith("Bulk")));
        assertEquals(new BigDecimal("-202.00"), find(aboveThreshold, "Bulk discount"));
    }

    @Test void airFreightDiscountAppliesOnlyAbove1000AndOnlyToFreight() {
        var quote = quote(1001, "USA", ShippingMode.Air, PackageType.Wood);
        assertEquals(new BigDecimal("30030.00"), find(quote, "Air freight ("));
        assertEquals(new BigDecimal("-4504.50"), find(quote, "Air freight discount"));
    }

    @Test void eachDestinationRateIsAppliedToOriginalMerchandiseSubtotal() {
        assertEquals(new BigDecimal("18.00"), find(quote(10, "USA", ShippingMode.Sea, PackageType.Wood), "USA"));
        assertEquals(new BigDecimal("13.00"), find(quote(10, "Bolivia", ShippingMode.Sea, PackageType.Wood), "Bolivia"));
        assertEquals(new BigDecimal("19.00"), find(quote(10, "India", ShippingMode.Sea, PackageType.Wood), "India"));
        assertEquals(new BigDecimal("15.00"), find(quote(10, "Japan", ShippingMode.Sea, PackageType.Wood), "other country"));
    }

    @Test void packageAdjustmentsUseTheMerchandiseSubtotal() {
        assertEquals(new BigDecimal("5.00"), find(quote(10, "India", ShippingMode.Sea, PackageType.Wood), "Wood packaging"));
        assertEquals(new BigDecimal("-1.00"), find(quote(10, "India", ShippingMode.Sea, PackageType.Cardboard), "Cardboard packaging"));
        assertEquals(new BigDecimal("10.00"), find(quote(10, "India", ShippingMode.Sea, PackageType.Plastic), "Plastic packaging"));
    }

    @Test void landSeaAndAirFreightAreCalculatedCorrectly() {
        assertEquals(new BigDecimal("100.00"), find(quote(10, "India", ShippingMode.Land, PackageType.Wood), "Land freight"));
        assertEquals(new BigDecimal("400.00"), find(quote(10, "India", ShippingMode.Sea, PackageType.Wood), "Sea freight"));
        assertEquals(new BigDecimal("300.00"), find(quote(10, "India", ShippingMode.Air, PackageType.Wood), "Air freight ("));
    }

    @Test void totalEqualsSumOfItemizedLines() {
        var quote = quote(101, "India", ShippingMode.Land, PackageType.Cardboard);
        BigDecimal sum = quote.breakdown().stream().map(PriceAdjustment::amount)
                .reduce(BigDecimal.ZERO.setScale(2), BigDecimal::add);
        assertEquals(sum, quote.total());
    }

    private QuoteResponse quote(int quantity, String country, ShippingMode mode, PackageType packageType) {
        var request = new QuoteRequest(Color.Red, Size.Large, quantity, country, mode);
        return pricingService.calculate(duck, request, packageType, List.of());
    }
    private BigDecimal find(QuoteResponse quote, String descriptionPart) {
        return quote.breakdown().stream().filter(line -> line.description().contains(descriptionPart))
                .map(PriceAdjustment::amount).findFirst().orElseThrow();
    }
}
