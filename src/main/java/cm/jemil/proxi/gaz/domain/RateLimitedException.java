/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain;

/** Too many requests from one client; answered with 429 and {@code Retry-After}. */
public class RateLimitedException extends DomainException {
  private final int retryAfterSeconds;

  public RateLimitedException(int retryAfterSeconds) {
    this(retryAfterSeconds, "Too many requests. Retry after " + retryAfterSeconds + " seconds.");
  }

  protected RateLimitedException(int retryAfterSeconds, String message) {
    super(ErrorCodes.PROXIGAZ_429_001, message);
    this.retryAfterSeconds = retryAfterSeconds;
  }

  public int getRetryAfterSeconds() {
    return retryAfterSeconds;
  }
}
