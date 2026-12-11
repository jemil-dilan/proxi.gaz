/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import java.math.BigDecimal;
import java.time.Instant;
import org.jspecify.annotations.Nullable;

/**
 * One row of the vendor order dashboard: an order whose current proposed offer addresses the
 * vendor, or that the vendor has confirmed. Never carries the client phone number (D16).
 */
public record VendorOrderSummary(
    String publicRef,
    OrderStatus status,
    String brandName,
    BigDecimal sizeKg,
    Money total,
    boolean isPickup,
    @Nullable String clientLandmark,
    @Nullable GeoPoint clientLocation,
    Instant createdAt,
    @Nullable Instant offerExpiresAt) {}
