package com.digitalharbor.duckstore.store.pricing;

import com.digitalharbor.duckstore.api.dto.StoreDtos.*;
import com.digitalharbor.duckstore.domain.*;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static com.digitalharbor.duckstore.store.pricing.PricingPolicy.*;

@Service
public class PricingService implements PricingCalculator {
    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(CURRENCY_SCALE);
    private final CountrySurchargePolicy countrySurchargePolicy;

    public PricingService(CountrySurchargePolicy countrySurchargePolicy) {
        this.countrySurchargePolicy = countrySurchargePolicy;
    }

    @Override
    public QuoteResponse calculate(Duck duck, QuoteRequest request, PackageType packageType,
                                   List<Protection> protections) {
        BigDecimal merchandiseSubtotal = money(duck.getPrice().multiply(BigDecimal.valueOf(request.quantity())));
        List<PriceAdjustment> adjustments = new ArrayList<>();
        adjustments.add(new PriceAdjustment("Merchandise (" + request.quantity() + " × " +
                duck.getPrice().toPlainString() + ")", merchandiseSubtotal));

        addBulkDiscount(adjustments, request.quantity(), merchandiseSubtotal);
        addPackagingAdjustment(adjustments, packageType, merchandiseSubtotal);
        addCountryAdjustment(adjustments, request.country(), merchandiseSubtotal);
        addFreight(adjustments, request.quantity(), request.shippingMode());

        BigDecimal total = adjustments.stream()
                .map(PriceAdjustment::amount)
                .reduce(ZERO, BigDecimal::add);

        return new QuoteResponse(duck.getId(), duck.getPrice(), packageType, List.copyOf(protections),
                merchandiseSubtotal, money(total), List.copyOf(adjustments));
    }

    private void addBulkDiscount(List<PriceAdjustment> adjustments, int quantity, BigDecimal subtotal) {
        if (quantity > BULK_DISCOUNT_THRESHOLD) {
            addPercentage(adjustments, "Bulk discount 20%", subtotal, BULK_DISCOUNT_RATE.negate());
        }
    }

    private void addPackagingAdjustment(List<PriceAdjustment> adjustments, PackageType packageType,
                                        BigDecimal subtotal) {
        switch (packageType) {
            case Wood -> addPercentage(adjustments, "Wood packaging surcharge 5%", subtotal, WOOD_SURCHARGE_RATE);
            case Plastic -> addPercentage(adjustments, "Plastic packaging surcharge 10%", subtotal, PLASTIC_SURCHARGE_RATE);
            case Cardboard -> addPercentage(adjustments, "Cardboard packaging discount 1%", subtotal,
                    CARDBOARD_DISCOUNT_RATE.negate());
        }
    }

    private void addCountryAdjustment(List<PriceAdjustment> adjustments, String country, BigDecimal subtotal) {
        CountrySurchargePolicy.CountrySurcharge surcharge = countrySurchargePolicy.surchargeFor(country);
        addPercentage(adjustments, surcharge.description(), subtotal, surcharge.rate());
    }

    private void addFreight(List<PriceAdjustment> adjustments, int quantity, ShippingMode shippingMode) {
        switch (shippingMode) {
            case Sea -> addFixed(adjustments, "Sea freight", SEA_FREIGHT);
            case Land -> addFixed(adjustments, "Land freight (" + quantity + " × $10)",
                    LAND_FREIGHT_PER_UNIT.multiply(BigDecimal.valueOf(quantity)));
            case Air -> addAirFreight(adjustments, quantity);
        }
    }

    private void addAirFreight(List<PriceAdjustment> adjustments, int quantity) {
        BigDecimal freight = AIR_FREIGHT_PER_UNIT.multiply(BigDecimal.valueOf(quantity));
        if (quantity > AIR_DISCOUNT_THRESHOLD) {
            BigDecimal discount = money(freight.multiply(AIR_FREIGHT_DISCOUNT_RATE));
            addFixed(adjustments, "Air freight (" + quantity + " × $30)", freight);
            addFixed(adjustments, "Air freight discount 15%", discount.negate());
            return;
        }
        addFixed(adjustments, "Air freight (" + quantity + " × $30)", freight);
    }

    private void addPercentage(List<PriceAdjustment> adjustments, String description,
                               BigDecimal base, BigDecimal rate) {
        addFixed(adjustments, description, base.multiply(rate));
    }

    private void addFixed(List<PriceAdjustment> adjustments, String description, BigDecimal amount) {
        adjustments.add(new PriceAdjustment(description, money(amount)));
    }

    private BigDecimal money(BigDecimal amount) {
        return amount.setScale(CURRENCY_SCALE, ROUNDING_MODE);
    }
}
