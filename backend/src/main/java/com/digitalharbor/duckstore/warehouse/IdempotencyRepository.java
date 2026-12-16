package com.digitalharbor.duckstore.warehouse;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.Optional;

public interface IdempotencyRepository extends JpaRepository<IdempotencyRecord, String> {
    @Query(value = "INSERT IGNORE INTO api_idempotency(idempotency_key,request_hash,created_at) " +
            "VALUES (:key,:hash,CURRENT_TIMESTAMP(6))", nativeQuery = true)
    @Modifying
    int insertIfAbsent(@Param("key") String key, @Param("hash") String hash);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select entry from IdempotencyRecord entry where entry.idempotencyKey = :key")
    Optional<IdempotencyRecord> findLockedByKey(@Param("key") String key);
}
