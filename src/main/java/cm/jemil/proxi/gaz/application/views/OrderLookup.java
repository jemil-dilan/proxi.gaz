/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import cm.jemil.proxi.gaz.domain.order.Order;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import java.time.Instant;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/**
 * An order as read for a lifecycle decision, with the state the {@link Order} aggregate does not
 * carry: handover-code state, confirmed vendor, lifecycle timestamps, the fallback attempt count,
 * and the optimistic-lock version.
 */
public record OrderLookup(
    Order order,
    OrderStatus status,
    int codeAttempts,
    boolean codeLocked,
    @Nullable UUID confirmedVendorId,
    @Nullable Instant confirmedAt,
    @Nullable Instant startedAt,
    @Nullable Instant deliveredAt,
    @Nullable Instant clientConfirmedAt,
    int attemptCount,
    int version) {

  public OrderLookup {
    if (order == null || status == null) {
      throw new IllegalArgumentException("order lookup fields must not be null");
    }
  }
}
