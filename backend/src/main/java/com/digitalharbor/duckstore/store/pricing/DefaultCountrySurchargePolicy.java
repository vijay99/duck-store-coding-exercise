package com.digitalharbor.duckstore.store.pricing;

import org.springframework.stereotype.Component;
import java.util.Locale;

import static com.digitalharbor.duckstore.store.pricing.PricingPolicy.*;

@Component
public class DefaultCountrySurchargePolicy implements CountrySurchargePolicy {
    @Override
    public CountrySurcharge surchargeFor(String country) {
        String normalizedCountry = country.trim().toLowerCase(Locale.ROOT);
        return switch (normalizedCountry) {
            case "usa", "united states", "united states of america" ->
                    new CountrySurcharge("Destination surcharge (USA) 18%", USA_SURCHARGE_RATE);
            case "bolivia" -> new CountrySurcharge("Destination surcharge (Bolivia) 13%", BOLIVIA_SURCHARGE_RATE);
            case "india" -> new CountrySurcharge("Destination surcharge (India) 19%", INDIA_SURCHARGE_RATE);
            default -> new CountrySurcharge("Destination surcharge (other country) 15%", DEFAULT_COUNTRY_SURCHARGE_RATE);
        };
    }
}
