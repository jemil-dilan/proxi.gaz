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
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderNotFoundException;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/**
 * The client confirms the bottle was received, closing the loop on the handover code. Allowed only
 * from {@code LIVREE}; the 24-hour auto-close that caps it is not part of this slice.
 */
@RequiredArgsConstructor
public class ConfirmReceptionUseCase {

  private static final OrderStatus TARGET = OrderStatus.LIVREE_VERIFIEE;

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
          TrackingTokenVerifier.verify(lookup, command.trackingToken());
          var order = lookup.order();
          if (!lookup.status().canTransitionTo(TARGET)) {
            throw new InvalidOrderStatusTransitionException(lookup.status(), TARGET);
          }
          var now = clock.now();
          var event =
              new OrderEvent(
                  UUID.randomUUID(),
                  order.id(),
                  null,
                  OrderEvent.Type.CLIENT_CONFIRMED_RECEPTION,
                  lookup.status().name(),
                  TARGET.name(),
                  OrderEvent.ActorType.CLIENT,
                  null,
                  Map.of(),
                  now);
          orderRepository.saveOrderTransition(
              order.id(),
              lookup.version(),
              new OrderTransition(TARGET, null, null, null, null, null, now, null, null, false),
              List.of(event));
          return new Response(TARGET);
        });
  }

  public record Command(String publicRef, String trackingToken) {}

  public record Response(OrderStatus status) {}
}
