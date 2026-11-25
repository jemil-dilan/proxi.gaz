/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.security;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.RateLimiter;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * In-memory token bucket rate limiter implementation (D17). Uses a simple token bucket algorithm
 * with fixed window.
 */
public class InMemoryTokenBucketRateLimiter implements RateLimiter {

  /** Above this many tracked keys, idle ones are dropped (one key per client IP is public). */
  static final int DEFAULT_SWEEP_THRESHOLD = 10_000;

  private final Clock clock;
  private final int sweepThreshold;

  // Map: key -> TokenBucket
  private final Map<String, TokenBucket> buckets = new ConcurrentHashMap<>();

  public InMemoryTokenBucketRateLimiter(Clock clock) {
    this(clock, DEFAULT_SWEEP_THRESHOLD);
  }

  InMemoryTokenBucketRateLimiter(Clock clock, int sweepThreshold) {
    this.clock = clock;
    this.sweepThreshold = sweepThreshold;
  }

  @Override
  public boolean allow(String key, int maxAttempts, int windowSeconds) {
    var now = clock.now();
    if (buckets.size() >= sweepThreshold) {
      // A bucket whose window has ended has no effect any more: the next call would reset it.
      buckets.values().removeIf(bucket -> bucket.isIdle(now));
    }
    var bucket = buckets.computeIfAbsent(key, _ -> new TokenBucket(maxAttempts, windowSeconds));
    return bucket.allow(now);
  }

  /** Number of keys currently tracked; for tests. */
  int trackedKeys() {
    return buckets.size();
  }

  @Override
  public int getRetryAfterSeconds(String key) {
    var bucket = buckets.get(key);
    if (bucket == null) {
      return 0;
    }
    return bucket.getRetryAfterSeconds(clock.now());
  }

  /** Clears all buckets. Intended for test isolation (e.g. Cucumber scenarios). */
  public void clear() {
    buckets.clear();
  }

  /** Token bucket for rate limiting. Tracks attempts within a sliding window. */
  private static class TokenBucket {
    private final int maxAttempts;
    private final int windowSeconds;
    private int attempts;
    private long windowStartMs;

    TokenBucket(int maxAttempts, int windowSeconds) {
      this.maxAttempts = maxAttempts;
      this.windowSeconds = windowSeconds;
      this.attempts = 0;
      this.windowStartMs = Long.MIN_VALUE; // Sentinel value for "not initialized"
    }

    synchronized boolean allow(Instant now) {
      long currentMs = now.toEpochMilli();

      // Reset if window has expired or not yet initialized
      if (windowStartMs == Long.MIN_VALUE || currentMs - windowStartMs > windowSeconds * 1000L) {
        attempts = 1;
        windowStartMs = currentMs;
        return true;
      }

      // Within current window
      if (attempts < maxAttempts) {
        attempts++;
        return true;
      }

      return false;
    }

    synchronized boolean isIdle(Instant now) {
      return windowStartMs == Long.MIN_VALUE
          || now.toEpochMilli() - windowStartMs > windowSeconds * 1000L;
    }

    synchronized int getRetryAfterSeconds(Instant now) {
      if (attempts < maxAttempts) {
        return 0;
      }
      long currentMs = now.toEpochMilli();
      long elapsed = currentMs - windowStartMs;
      long remaining = windowSeconds * 1000L - elapsed;
      // If window has expired, no retry needed (limit has reset)
      if (remaining <= 0) {
        return 0;
      }
      return (int) Math.ceil(remaining / 1000.0);
    }
  }
}
