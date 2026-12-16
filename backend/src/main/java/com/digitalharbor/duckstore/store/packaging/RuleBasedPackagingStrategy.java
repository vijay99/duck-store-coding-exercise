package com.digitalharbor.duckstore.store.packaging;

import com.digitalharbor.duckstore.domain.*;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class RuleBasedPackagingStrategy implements PackagingStrategy {
    @Override
    public PackageType packageFor(Size size) {
        return switch (size) {
            case XLarge, Large -> PackageType.Wood;
            case Medium -> PackageType.Cardboard;
            case Small, XSmall -> PackageType.Plastic;
        };
    }

    @Override
    public List<Protection> protectionsFor(Size size, ShippingMode shippingMode) {
        PackageType packageType = packageFor(size);
        return switch (shippingMode) {
            case Sea -> List.of(Protection.MoistureAbsorbingBeads, Protection.BubbleWrapBags);
            case Land -> List.of(Protection.PolystyreneBalls);
            case Air -> packageType == PackageType.Plastic
                    ? List.of(Protection.BubbleWrapBags)
                    : List.of(Protection.PolystyreneBalls);
        };
    }
}
