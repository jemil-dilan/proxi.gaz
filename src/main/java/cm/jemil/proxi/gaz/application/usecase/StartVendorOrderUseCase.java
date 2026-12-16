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
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;

/** The confirmed vendor starts delivery (or prepares a pickup order). */
@RequiredArgsConstructor
public class StartVendorOrderUseCase {

  private static final OrderStatus TARGET = OrderStatus.EN_COURS;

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
          if (!Objects.equals(lookup.confirmedVendorId(), command.vendorId().value())) {
            throw new OrderNotFoundException();
          }
          if (!lookup.status().canTransitionTo(TARGET)) {
            throw new InvalidOrderStatusTransitionException(lookup.status(), TARGET);
          }
          var now = clock.now();
          var event =
              new OrderEvent(
                  UUID.randomUUID(),
                  order.id(),
                  null,
                  OrderEvent.Type.DELIVERY_STARTED,
                  lookup.status().name(),
                  TARGET.name(),
                  OrderEvent.ActorType.VENDOR,
                  command.vendorId().value(),
                  Map.of(),
                  now);
          orderRepository.saveOrderTransition(
              order.id(),
              lookup.version(),
              new OrderTransition(TARGET, null, null, null, now, null, null, null, null, false),
              List.of(event));
          return new Response(TARGET);
        });
  }

  public record Command(VendorId vendorId, String publicRef) {}

  public record Response(OrderStatus status) {}
}
