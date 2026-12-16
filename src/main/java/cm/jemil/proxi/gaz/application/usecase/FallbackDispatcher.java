/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository.OrderTransition;
import cm.jemil.proxi.gaz.application.views.FallbackCandidate;
import cm.jemil.proxi.gaz.application.views.OrderLookup;
import cm.jemil.proxi.gaz.domain.order.OfferStatus;
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderOffer;
import cm.jemil.proxi.gaz.domain.order.OrderOfferId;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import cm.jemil.proxi.gaz.domain.order.TerminalReason;
import cm.jemil.proxi.gaz.domain.pricing.PriceBreakdown;
import cm.jemil.proxi.gaz.domain.pricing.PriceCalculator;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

/**
 * Dispatches a fallback offer after the current one was refused or expired (ADR 0003, ADR 0004).
 *
 * <p>Eligibility: same brand and bottle size, vendor active and open with the brand sellable now,
 * not already offered this order, within the search radius of the client. The price rule (ADR 0003)
 * keeps only candidates whose total is at most the quoted total; the excluded count is logged as
 * {@code FALLBACK_PRICE_EXCLUDED}. Ranking: distance ascending, reliability descending (a missing
 * score counts as a neutral 50), total ascending, vendor id. Pickup orders never fall back (ADR
 * 0004, D4b): they expire straight away.
 *
 * <p>Must run inside the caller's transaction.
 */
@Slf4j
@RequiredArgsConstructor
public class FallbackDispatcher {

  private static final int MAX_ATTEMPTS = 3;

  private final OrderRepository orderRepository;
  private final Configurations configurations;

  public void dispatch(OrderLookup lookup, Instant now) {
    var order = lookup.order();
    if (order.isPickup()) {
      expire(lookup, TerminalReason.PICKUP_NO_FALLBACK, now);
      return;
    }
    if (lookup.attemptCount() >= MAX_ATTEMPTS) {
      expire(lookup, TerminalReason.ATTEMPTS_EXHAUSTED, now);
      return;
    }
    var location = order.clientLocation();
    if (location == null) {
      expire(lookup, TerminalReason.NO_ELIGIBLE_VENDOR, now);
      return;
    }
    var candidates =
        orderRepository.findFallbackCandidates(
            order.id().value(),
            order.brandId().value(),
            order.size().kg(),
            location.latitude(),
            location.longitude(),
            configurations.searchRadiusMeters(),
            now);

    FallbackCandidate best = null;
    PriceBreakdown bestBreakdown = null;
    var priceExcluded = 0;
    for (var candidate : candidates) {
      var breakdown = quote(order, candidate);
      if (breakdown.total().amount().compareTo(order.quotedTotal().amount()) > 0) {
        priceExcluded++;
        continue;
      }
      if (best == null || beats(candidate, breakdown, best, bestBreakdown)) {
        best = candidate;
        bestBreakdown = breakdown;
      }
    }
    if (priceExcluded > 0) {
      log.info(
          "FALLBACK_PRICE_EXCLUDED order={} excluded={}", order.publicRef().value(), priceExcluded);
    }
    if (best == null) {
      expire(lookup, TerminalReason.NO_ELIGIBLE_VENDOR, now);
      return;
    }
    rePropose(lookup, best, bestBreakdown, now);
  }

  /**
   * Whether {@code candidate} ranks above {@code incumbent}: distance ascending, reliability
   * descending (a missing score counts as a neutral 50), total ascending, vendor id as tiebreak.
   */
  private boolean beats(
      FallbackCandidate candidate,
      PriceBreakdown candidateTotal,
      FallbackCandidate incumbent,
      PriceBreakdown incumbentTotal) {
    var byDistance = Double.compare(candidate.distanceMeters(), incumbent.distanceMeters());
    if (byDistance != 0) {
      return byDistance < 0;
    }
    var byReliability =
        Integer.compare(reliability(incumbent), reliability(candidate)); // descending
    if (byReliability != 0) {
      return byReliability < 0;
    }
    var byTotal = candidateTotal.total().amount().compareTo(incumbentTotal.total().amount());
    if (byTotal != 0) {
      return byTotal < 0;
    }
    return candidate.vendorId().value().compareTo(incumbent.vendorId().value()) < 0;
  }

  private int reliability(FallbackCandidate candidate) {
    return candidate.reliabilityScore() == null ? 50 : candidate.reliabilityScore();
  }

  /** The candidate's own prices through the single price rule, at the order's terms. */
  private PriceBreakdown quote(cm.jemil.proxi.gaz.domain.order.Order order, FallbackCandidate c) {
    var terms =
        new OfferTerms(
            order.brandId(),
            order.size(),
            new Price(c.priceWithExchange()),
            new Price(c.priceWithoutExchange()),
            true,
            null);
    var feeType = c.deliveryFeeType() == null ? null : DeliveryFeeType.from(c.deliveryFeeType());
    return PriceCalculator.quote(
        terms, feeType, c.deliveryFeeAmount(), order.hasEmptyBottle(), false);
  }

  private void rePropose(
      OrderLookup lookup, FallbackCandidate candidate, PriceBreakdown breakdown, Instant now) {
    var order = lookup.order();
    var newOffer =
        new OrderOffer(
            OrderOfferId.generate(),
            order.id(),
            candidate.vendorId(),
            VendorOfferId.from(candidate.vendorBrandId()),
            OfferStatus.PROPOSED,
            lookup.attemptCount() + 1,
            breakdown,
            now,
            now.plus(Duration.ofSeconds(configurations.orderOfferTtlSeconds())));
    var event =
        new OrderEvent(
            UUID.randomUUID(),
            order.id(),
            newOffer.id(),
            OrderEvent.Type.OFFER_CREATED,
            null,
            OfferStatus.PROPOSED.name(),
            OrderEvent.ActorType.SYSTEM,
            null,
            Map.of(),
            now);
    orderRepository.insertFallbackOffer(
        order.id().value(), lookup.version(), newOffer, List.of(event));
  }

  private void expire(OrderLookup lookup, TerminalReason reason, Instant now) {
    var order = lookup.order();
    var event =
        new OrderEvent(
            UUID.randomUUID(),
            order.id(),
            null,
            OrderEvent.Type.ORDER_EXPIRED,
            lookup.status().name(),
            OrderStatus.EXPIREE.name(),
            OrderEvent.ActorType.SYSTEM,
            null,
            Map.of("reason", reason.name()),
            now);
    orderRepository.saveOrderTransition(
        order.id(),
        lookup.version(),
        new OrderTransition(
            OrderStatus.EXPIREE, null, null, null, null, null, null, now, reason.name(), true),
        List.of(event));
  }
}
