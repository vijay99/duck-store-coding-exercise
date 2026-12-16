package com.digitalharbor.duckstore.warehouse;

import com.digitalharbor.duckstore.domain.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.UUID;

public interface DuckRepository extends JpaRepository<Duck, UUID> {
    Page<Duck> findByDeletedFalse(Pageable pageable);
    Optional<Duck> findFirstByColorAndSizeAndDeletedFalseOrderByPriceAsc(Color color, Size size);
    Optional<Duck> findByColorAndSizeAndPrice(Color color, Size size, BigDecimal price);

    // The unique key arbitrates concurrent inserts; the UPDATE increments quantity atomically.
    @Modifying(flushAutomatically = true)
    @Query(value = "INSERT INTO ducks(id,color,size,price,quantity,deleted) " +
            "VALUES (UUID(),:color,:size,:price,:quantity,false) " +
            "ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity), deleted = false",
            nativeQuery = true)
    int atomicMerge(@Param("color") String color, @Param("size") String size,
                    @Param("price") BigDecimal price, @Param("quantity") int quantity);
}
