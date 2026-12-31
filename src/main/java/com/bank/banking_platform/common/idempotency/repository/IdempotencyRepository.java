package com.bank.banking_platform.common.idempotency.repository;

import com.bank.banking_platform.common.idempotency.entity.IdempotencyKey;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * Idempotency key veritabanı işlemleri.
 */
@Repository
public interface IdempotencyRepository extends JpaRepository<IdempotencyKey, UUID> {

    Optional<IdempotencyKey> findByKey(@Param("key") String key);

    boolean existsByKey(@Param("key") String key);

    @Query("DELETE FROM IdempotencyKey k WHERE k.expiresAt < :now")
    int deleteExpired(@Param("now") Instant now);
}
