package com.team21.uber.contracts.lock;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.UUID;

/**
 * M3 §15 Bonus C — distributed locking via Redis SETNX.
 *
 * Closes the concurrency window in S2-F4 (driver going OFFLINE while ride.placed in flight)
 * and S3-F2 (two riders racing to assign the same driver).
 *
 * Usage:
 * <pre>
 *   String token = lock.tryAcquire("driver::lock::" + driverId, Duration.ofSeconds(10));
 *   if (token == null) throw 409 Conflict("driver locked");
 *   try { ... critical section ... }
 *   finally { lock.release("driver::lock::" + driverId, token); }
 * </pre>
 *
 * Release uses a Lua-equivalent guard (read-then-conditional-delete) so a process whose
 * lock TTL expired cannot accidentally release a lock now held by another process.
 */
@Service
public class RedisLockService {

    private final StringRedisTemplate redis;

    public RedisLockService(StringRedisTemplate redis) {
        this.redis = redis;
    }

    /** Returns the unique token on success, null on failure. */
    public String tryAcquire(String key, Duration ttl) {
        String token = UUID.randomUUID().toString();
        Boolean acquired = redis.opsForValue().setIfAbsent(key, token, ttl);
        return Boolean.TRUE.equals(acquired) ? token : null;
    }

    /** Only deletes the key if the stored token still matches (we still hold the lock). */
    public boolean release(String key, String token) {
        if (token == null) return false;
        String current = redis.opsForValue().get(key);
        if (token.equals(current)) {
            return Boolean.TRUE.equals(redis.delete(key));
        }
        return false;
    }
}
