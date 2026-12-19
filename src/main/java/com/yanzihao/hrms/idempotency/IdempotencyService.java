package com.yanzihao.hrms.idempotency;

import java.time.Duration;

public interface IdempotencyService {

    /**
     * Acquire a short-lived processing lock for an idempotency key.
     *
     * @return true when this caller acquired the lock; false when another request is processing it
     */
    boolean tryAcquire(String key, Duration ttl);
}
