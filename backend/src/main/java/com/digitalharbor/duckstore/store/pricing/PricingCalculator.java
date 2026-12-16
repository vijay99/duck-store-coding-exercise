package com.digitalharbor.duckstore.store.pricing;

import com.digitalharbor.duckstore.api.dto.StoreDtos.*;
import com.digitalharbor.duckstore.domain.*;
import java.util.List;

public interface PricingCalculator {
    QuoteResponse calculate(Duck duck, QuoteRequest request, PackageType packageType,
                            List<Protection> protections);
}
