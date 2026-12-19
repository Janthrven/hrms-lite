package com.yanzihao.hrms.idempotency;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
@ConditionalOnProperty(prefix = "app.redis", name = "enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryIdempotencyService implements IdempotencyService {

    private final ConcurrentHashMap<String, Long> locks = new ConcurrentHashMap<>();

    @Override
    public boolean tryAcquire(String key, Duration ttl) {
        long now = System.currentTimeMillis();
        long expiresAt = now + ttl.toMillis();
        AtomicBoolean acquired = new AtomicBoolean(false);
        locks.compute(key, (k, existingExpiry) -> {
            if (existingExpiry == null || existingExpiry < now) {
                acquired.set(true);
                return expiresAt;
            }
            return existingExpiry;
        });
        return acquired.get();
    }
}
