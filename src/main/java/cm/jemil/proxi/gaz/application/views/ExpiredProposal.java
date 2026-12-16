/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import java.util.UUID;

/** An order whose current offer is expired and still {@code PROPOSED}: the sweeper's input. */
public record ExpiredProposal(UUID orderId, UUID offerId, String publicRef) {}
