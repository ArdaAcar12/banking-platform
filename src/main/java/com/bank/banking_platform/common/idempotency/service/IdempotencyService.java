package com.bank.banking_platform.common.idempotency.service;

import com.bank.banking_platform.common.idempotency.entity.IdempotencyKey;
import com.bank.banking_platform.common.idempotency.repository.IdempotencyRepository;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * İstek kimliği (idempotency key) yönetimi.
 * Aynı key ile gelen tekrar istekleri tespit eder ve engeller.
 */
@Service
@RequiredArgsConstructor
public class IdempotencyService {

    private static final Duration DEFAULT_TTL = Duration.ofMinutes(5);

    private final IdempotencyRepository idempotencyRepository;

    /**
     * Verilen key'in daha önce kullanılıp kullanılmadığını kontrol eder.
     * Key mevcut ve süresi dolmamışsa true döner (duplicate istek).
     * Key mevcut ama süresi dolmuşsa silinir ve false döner.
     * Key mevcut değilse false döner.
     *
     * @param key İstek kimliği (boş veya null ise kontrol atlanır)
     * @return true ise duplicate istek, false ise yeni istek
     */
    @Transactional(readOnly = true)
    public boolean isDuplicate(String key) {
        if (key == null || key.isBlank()) {
            return false;
        }

        Optional<IdempotencyKey> existing = idempotencyRepository.findByKey(key);
        if (existing.isEmpty()) {
            return false;
        }

        IdempotencyKey idempotencyKey = existing.get();
        if (idempotencyKey.getExpiresAt().isBefore(Instant.now())) {
            // Süresi dolmuş key'i temizle
            idempotencyRepository.delete(idempotencyKey);
            return false;
        }

        return true;
    }

    /**
     * Yeni bir idempotency key'i kaydeder.
     *
     * @param key İstek kimliği
     * @param ttl Key'in geçerlilik süresi (varsayılan 5 dakika)
     */
    @Transactional
    public void storeKey(String key, Duration ttl) {
        if (key == null || key.isBlank()) {
            return;
        }

        IdempotencyKey idempotencyKey = IdempotencyKey.builder()
            .key(key)
            .createdAt(Instant.now())
            .expiresAt(Instant.now().plusSeconds(ttl.getSeconds()))
            .build();

        idempotencyRepository.save(idempotencyKey);
    }

    /**
     * Varsayılan 5 dakika TTL ile key kaydeder.
     *
     * @param key İstek kimliği
     */
    @Transactional
    public void storeKey(String key) {
        storeKey(key, DEFAULT_TTL);
    }

    /**
     * Süresi dolmuş tüm key'leri temizler.
     */
    @Transactional
    public void cleanupExpired() {
        idempotencyRepository.deleteExpired(Instant.now());
    }
}
