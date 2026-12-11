/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

/** Reasons that explain why an order reached a terminal state. */
public enum TerminalReason {
  ATTEMPTS_EXHAUSTED,
  NO_ELIGIBLE_VENDOR,
  PICKUP_NO_FALLBACK,
  CLIENT_CANCELLED,
  ADMIN_CANCELLED,
  VENDOR_WITHDREW,
  DELIVERY_TIMEOUT
}
