/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import cm.jemil.proxi.gaz.domain.shared.Money;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/** The tracking screen's view of an order. Never contains the confirmation code. */
public record TrackedOrder(
    String publicRef,
    OrderStatus status,
    double sizeKg,
    Money unitPrice,
    Money deliveryFee,
    Money total,
    boolean isPickup,
    @Nullable String vendorName,
    Instant createdAt,
    @Nullable Instant confirmedAt,
    @Nullable Instant startedAt,
    @Nullable Instant deliveredAt,
    @Nullable Instant clientConfirmedAt,
    int attemptCount,
    @Nullable Instant offerExpiresAt) {}
