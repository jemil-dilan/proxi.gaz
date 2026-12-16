/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository.OrderTransition;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.domain.order.InvalidOrderStatusTransitionException;
import cm.jemil.proxi.gaz.domain.order.OfferStatus;
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderNotFoundException;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * The vendor accepts the order its current offer proposed. Locks the confirmed vendor and the
 * offer's price snapshot as the final total.
 */
@RequiredArgsConstructor
public class AcceptVendorOrderUseCase {

  private static final OrderStatus TARGET = OrderStatus.CONFIRMEE;

  private final OrderRepository orderRepository;
  private final Clock clock;
  private final UnitOfWork unitOfWork;

  public Response execute(Command command) {
    return unitOfWork.inTransaction(
        () -> {
          var lookup =
              orderRepository
                  .findByPublicRef(command.publicRef())
                  .orElseThrow(OrderNotFoundException::new);
          var order = lookup.order();
          if (!lookup.status().canTransitionTo(TARGET)) {
            throw new InvalidOrderStatusTransitionException(lookup.status(), TARGET);
          }
          var offer =
              orderRepository
                  .findProposedOffer(order.id())
                  .orElseThrow(
                      () -> new InvalidOrderStatusTransitionException(lookup.status(), TARGET));
          if (!offer.vendorId().equals(command.vendorId())) {
            throw new OrderNotFoundException();
          }
          var now = clock.now();
          if (!offer.expiresAt().isAfter(now)) {
            throw new InvalidOrderStatusTransitionException(lookup.status(), TARGET);
          }
          var event =
              new OrderEvent(
                  UUID.randomUUID(),
                  order.id(),
                  offer.id(),
                  OrderEvent.Type.VENDOR_ACCEPTED,
                  lookup.status().name(),
                  TARGET.name(),
                  OrderEvent.ActorType.VENDOR,
                  command.vendorId().value(),
                  Map.of(),
                  now);
          orderRepository.saveOrderTransition(
              order.id(),
              lookup.version(),
              new OrderTransition(
                  TARGET,
                  command.vendorId().value(),
                  offer.priceSnapshot().total(),
                  now,
                  null,
                  null,
                  null,
                  null,
                  null,
                  false),
              List.of(event));
          orderRepository.saveOfferTransition(offer.id(), OfferStatus.ACCEPTED, now, List.of());
          return new Response(TARGET);
        });
  }

  public record Command(VendorId vendorId, String publicRef) {}

  public record Response(OrderStatus status) {}
}
