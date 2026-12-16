package com.digitalharbor.duckstore.store.pricing;

import java.math.BigDecimal;
import java.math.RoundingMode;

/** Named business constants for the pricing rules in the exercise. */
public final class PricingPolicy {
    private PricingPolicy() { }
    public static final int CURRENCY_SCALE = 2;
    public static final RoundingMode ROUNDING_MODE = RoundingMode.HALF_UP;
    public static final int BULK_DISCOUNT_THRESHOLD = 100;
    public static final BigDecimal BULK_DISCOUNT_RATE = new BigDecimal("0.20");
    public static final BigDecimal WOOD_SURCHARGE_RATE = new BigDecimal("0.05");
    public static final BigDecimal PLASTIC_SURCHARGE_RATE = new BigDecimal("0.10");
    public static final BigDecimal CARDBOARD_DISCOUNT_RATE = new BigDecimal("0.01");
    public static final BigDecimal USA_SURCHARGE_RATE = new BigDecimal("0.18");
    public static final BigDecimal BOLIVIA_SURCHARGE_RATE = new BigDecimal("0.13");
    public static final BigDecimal INDIA_SURCHARGE_RATE = new BigDecimal("0.19");
    public static final BigDecimal DEFAULT_COUNTRY_SURCHARGE_RATE = new BigDecimal("0.15");
    public static final int AIR_DISCOUNT_THRESHOLD = 1_000;
    public static final BigDecimal AIR_FREIGHT_DISCOUNT_RATE = new BigDecimal("0.15");
    public static final BigDecimal SEA_FREIGHT = new BigDecimal("400.00");
    public static final BigDecimal LAND_FREIGHT_PER_UNIT = new BigDecimal("10.00");
    public static final BigDecimal AIR_FREIGHT_PER_UNIT = new BigDecimal("30.00");
}
