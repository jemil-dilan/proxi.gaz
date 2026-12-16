/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.domain.order.InvalidOfferStatusTransitionException;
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
 * The vendor refuses the order its current offer proposed (ADR 0003, ADR 0004). The offer becomes
 * {@code REFUSED} and the fallback dispatcher immediately proposes the next vendor. Refusing is
 * only possible while the order waits for a vendor and the current offer addresses this vendor.
 */
@RequiredArgsConstructor
public class RefuseVendorOrderUseCase {

  private final OrderRepository orderRepository;
  private final FallbackDispatcher fallbackDispatcher;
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
          if (lookup.status() != OrderStatus.EN_ATTENTE) {
            throw new InvalidOrderStatusTransitionException(lookup.status(), lookup.status());
          }
          var offer =
              orderRepository
                  .findProposedOffer(order.id())
                  .orElseThrow(
                      () ->
                          new InvalidOfferStatusTransitionException(
                              OfferStatus.PROPOSED, OfferStatus.REFUSED));
          if (!offer.vendorId().equals(command.vendorId())) {
            throw new OrderNotFoundException();
          }
          var now = clock.now();
          var event =
              new OrderEvent(
                  UUID.randomUUID(),
                  order.id(),
                  offer.id(),
                  OrderEvent.Type.VENDOR_REFUSED,
                  OfferStatus.PROPOSED.name(),
                  OfferStatus.REFUSED.name(),
                  OrderEvent.ActorType.VENDOR,
                  command.vendorId().value(),
                  Map.of(),
                  now);
          orderRepository.saveOfferTransition(offer.id(), OfferStatus.REFUSED, now, List.of(event));
          fallbackDispatcher.dispatch(lookup, now);
          return new Response(lookup.status());
        });
  }

  public record Command(VendorId vendorId, String publicRef) {}

  public record Response(OrderStatus status) {}
}
