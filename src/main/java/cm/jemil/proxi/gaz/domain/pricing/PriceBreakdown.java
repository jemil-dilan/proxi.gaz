/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.pricing;

import cm.jemil.proxi.gaz.domain.shared.Money;

/** What a client pays for one bottle: {@code total = unitPrice + deliveryFee}, whole FCFA. */
public record PriceBreakdown(Money unitPrice, Money deliveryFee, Money total) {}
