/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.views.ExpiredProposal;
import cm.jemil.proxi.gaz.domain.order.OfferStatus;
import cm.jemil.proxi.gaz.domain.order.OrderConcurrentModificationException;
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderId;
import cm.jemil.proxi.gaz.domain.order.OrderOfferId;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * The expiry sweep: for every order whose current offer expired while still {@code PROPOSED}, marks
 * the offer {@code EXPIRED} and lets the fallback dispatcher propose the next vendor or expire the
 * order (ADR 0003, ADR 0004). Each proposal is swept in its own transaction so one failure or
 * concurrent vendor answer does not abort the batch.
 */
@Slf4j
@RequiredArgsConstructor
public class ExpireProposedOffersUseCase {

  private final OrderRepository orderRepository;
  private final FallbackDispatcher fallbackDispatcher;
  private final Clock clock;
  private final UnitOfWork unitOfWork;

  public void execute() {
    var now = clock.now();
    var proposals = orderRepository.findExpiredProposedOffers(now);
    if (proposals.isEmpty()) {
      return;
    }
    log.info("OFFER_SWEEP scanned={} expiredProposals={}", now, proposals.size());
    for (var proposal : proposals) {
      try {
        unitOfWork.inTransaction(
            () -> {
              sweepOne(proposal, now);
              return Boolean.TRUE;
            });
      } catch (OrderConcurrentModificationException e) {
        log.info(
            "OFFER_SWEEP_CONCURRENT publicRef={} a vendor answered while sweeping",
            proposal.publicRef());
      } catch (RuntimeException e) {
        log.error("OFFER_SWEEP_FAILED publicRef={}", proposal.publicRef(), e);
      }
    }
  }

  private void sweepOne(ExpiredProposal proposal, Instant now) {
    var offerId = OrderOfferId.from(proposal.offerId());
    var event =
        new OrderEvent(
            UUID.randomUUID(),
            new OrderId(proposal.orderId()),
            offerId,
            OrderEvent.Type.OFFER_EXPIRED,
            OfferStatus.PROPOSED.name(),
            OfferStatus.EXPIRED.name(),
            OrderEvent.ActorType.SYSTEM,
            null,
            Map.of(),
            now);
    if (!orderRepository.expireOfferIfStillProposed(offerId, List.of(event))) {
      return; // a vendor accepted or refused it while we swept
    }
    var lookup = orderRepository.findByPublicRef(proposal.publicRef()).orElse(null);
    if (lookup == null || lookup.status() != OrderStatus.EN_ATTENTE) {
      return;
    }
    fallbackDispatcher.dispatch(lookup, now);
  }
}
