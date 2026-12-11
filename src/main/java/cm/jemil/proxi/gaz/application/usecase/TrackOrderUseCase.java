/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.application.views.TrackedOrder;
import cm.jemil.proxi.gaz.domain.order.OrderNotFoundException;
import lombok.RequiredArgsConstructor;

/** Builds the tracking screen's view of an order, gated by the tracking token. */
@RequiredArgsConstructor
public class TrackOrderUseCase {

  private final OrderRepository orderRepository;
  private final VendorRepository vendorRepository;

  public Response execute(Command command) {
    var lookup =
        orderRepository
            .findByPublicRef(command.publicRef())
            .orElseThrow(OrderNotFoundException::new);
    TrackingTokenVerifier.verify(lookup, command.trackingToken());
    var order = lookup.order();
    var vendor = vendorRepository.findById(order.requestedVendorId());
    var tracked =
        new TrackedOrder(
            order.publicRef().value(),
            lookup.status(),
            order.size().kg().doubleValue(),
            order.unitPrice(),
            order.deliveryFee(),
            order.quotedTotal(),
            order.isPickup(),
            vendor.getName().value(),
            order.createdAt(),
            lookup.confirmedAt(),
            lookup.startedAt(),
            lookup.deliveredAt(),
            lookup.clientConfirmedAt());
    return new Response(tracked);
  }

  public record Command(String publicRef, String trackingToken) {}

  public record Response(TrackedOrder order) {}
}
