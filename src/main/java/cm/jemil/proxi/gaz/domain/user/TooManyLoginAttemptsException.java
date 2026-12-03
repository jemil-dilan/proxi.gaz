/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.user;

import cm.jemil.proxi.gaz.domain.RateLimitedException;

/** Exception thrown when too many login attempts are made. */
public class TooManyLoginAttemptsException extends RateLimitedException {

  public TooManyLoginAttemptsException(int retryAfterSeconds) {
    super(
        retryAfterSeconds,
        "Too many login attempts. Retry after " + retryAfterSeconds + " seconds.");
  }
}
