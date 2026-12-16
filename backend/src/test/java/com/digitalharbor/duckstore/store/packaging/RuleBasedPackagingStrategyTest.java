package com.digitalharbor.duckstore.store.packaging;

import com.digitalharbor.duckstore.domain.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RuleBasedPackagingStrategyTest {
    private final RuleBasedPackagingStrategy strategy = new RuleBasedPackagingStrategy();
    @Test void packageTypeIsSelectedBySize() {
        assertEquals(PackageType.Wood, strategy.packageFor(Size.XLarge));
        assertEquals(PackageType.Wood, strategy.packageFor(Size.Large));
        assertEquals(PackageType.Cardboard, strategy.packageFor(Size.Medium));
        assertEquals(PackageType.Plastic, strategy.packageFor(Size.Small));
        assertEquals(PackageType.Plastic, strategy.packageFor(Size.XSmall));
    }
    @Test void protectionDependsOnShippingAndPackage() {
        assertEquals(java.util.List.of(Protection.PolystyreneBalls), strategy.protectionsFor(Size.Large, ShippingMode.Air));
        assertEquals(java.util.List.of(Protection.BubbleWrapBags), strategy.protectionsFor(Size.Small, ShippingMode.Air));
        assertEquals(java.util.List.of(Protection.PolystyreneBalls), strategy.protectionsFor(Size.Medium, ShippingMode.Land));
        assertEquals(java.util.List.of(Protection.MoistureAbsorbingBeads, Protection.BubbleWrapBags),
                strategy.protectionsFor(Size.XSmall, ShippingMode.Sea));
    }
}
