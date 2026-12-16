/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository.OrderTransition;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.domain.order.HandoverCodeLockedException;
import cm.jemil.proxi.gaz.domain.order.InvalidOrderStatusTransitionException;
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderNotFoundException;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import cm.jemil.proxi.gaz.domain.order.WrongHandoverCodeException;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

/**
 * The confirmed vendor validates the 4-digit handover code, moving the order to {@code LIVREE}.
 * Three wrong codes lock the order until an administrator resets it (analysis D8).
 *
 * <p>Rejections are raised only after the transaction commits, so a wrong code still persists its
 * attempt count and audit event.
 */
@RequiredArgsConstructor
public class HandOverOrderUseCase {

  private static final OrderStatus TARGET = OrderStatus.LIVREE;
  private static final int MAX_CODE_ATTEMPTS = 3;

  private final OrderRepository orderRepository;
  private final Clock clock;
  private final UnitOfWork unitOfWork;

  public Response execute(Command command) {
    var outcome = unitOfWork.inTransaction(() -> decideInsideTransaction(command));
    return switch (outcome) {
      case Confirmed ignored -> new Response(TARGET, null);
      case Wrong wrong -> throw new WrongHandoverCodeException(wrong.attemptsLeft());
      case Locked ignored -> throw new HandoverCodeLockedException();
    };
  }

  private Outcome decideInsideTransaction(Command command) {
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
    if (lookup.codeLocked()) {
      return new Locked();
    }
    if (order.confirmationCode().matches(command.code())) {
      var event =
          new OrderEvent(
              UUID.randomUUID(),
              order.id(),
              null,
              OrderEvent.Type.HANDOVER_CONFIRMED,
              lookup.status().name(),
              TARGET.name(),
              OrderEvent.ActorType.VENDOR,
              command.vendorId().value(),
              Map.of(),
              now);
      orderRepository.saveOrderTransition(
          order.id(),
          lookup.version(),
          new OrderTransition(TARGET, null, null, null, null, now, null, null, null, true),
          List.of(event));
      return new Confirmed();
    }
    var event =
        new OrderEvent(
            UUID.randomUUID(),
            order.id(),
            null,
            OrderEvent.Type.CODE_REJECTED,
            lookup.status().name(),
            lookup.status().name(),
            OrderEvent.ActorType.VENDOR,
            command.vendorId().value(),
            Map.of(),
            now);
    var attempts = orderRepository.incrementCodeAttempts(order.id(), now, now, List.of(event));
    return attempts >= MAX_CODE_ATTEMPTS ? new Locked() : new Wrong(MAX_CODE_ATTEMPTS - attempts);
  }

  public record Command(VendorId vendorId, String publicRef, String code) {}

  /**
   * @param attemptsLeft remaining wrong-code attempts, {@code null} when the code was accepted
   */
  public record Response(OrderStatus status, @Nullable Integer attemptsLeft) {}

  private sealed interface Outcome {}

  private record Confirmed() implements Outcome {}

  private record Wrong(int attemptsLeft) implements Outcome {}

  private record Locked() implements Outcome {}
}
