package com.digitalharbor.duckstore.store.pricing;

import java.math.BigDecimal;

public interface CountrySurchargePolicy {
    CountrySurcharge surchargeFor(String country);
    record CountrySurcharge(String description, BigDecimal rate) { }
}
