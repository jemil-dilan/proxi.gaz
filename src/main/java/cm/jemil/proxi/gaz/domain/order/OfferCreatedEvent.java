/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.time.Instant;

/** Application event published only after the order and initial offer commit. */
public record OfferCreatedEvent(
    OrderId orderId, OrderOfferId offerId, VendorId vendorId, Instant expiresAt) {}
