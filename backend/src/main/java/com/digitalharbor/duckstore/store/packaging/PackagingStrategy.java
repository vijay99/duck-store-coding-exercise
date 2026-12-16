package com.digitalharbor.duckstore.store.packaging;
import com.digitalharbor.duckstore.domain.*;
import java.util.List;
public interface PackagingStrategy {
    PackageType packageFor(Size size);
    List<Protection> protectionsFor(Size size, ShippingMode shippingMode);
}
