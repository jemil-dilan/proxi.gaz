/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.outbound;

import cm.jemil.proxi.gaz.application.views.ExpiredProposal;
import cm.jemil.proxi.gaz.application.views.FallbackCandidate;
import cm.jemil.proxi.gaz.application.views.OrderLookup;
import cm.jemil.proxi.gaz.application.views.VendorOrderSummary;
import cm.jemil.proxi.gaz.domain.order.OfferStatus;
import cm.jemil.proxi.gaz.domain.order.Order;
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderId;
import cm.jemil.proxi.gaz.domain.order.OrderOffer;
import cm.jemil.proxi.gaz.domain.order.OrderOfferId;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PageData;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Persistence port for the order lifecycle (creation and status transitions). */
public interface OrderRepository {

  /** Reserves an available active slot while the caller's transaction holds the phone lock. */
  int reserveActiveSlot(PhoneNumber clientPhone);

  /**
   * Inserts the order, its initial offer, and its creation audit events in the caller's
   * transaction.
   */
  void insert(Order order, OrderOffer offer, List<OrderEvent> events);

  /**
   * The order with the given public reference, with the handover-code state the aggregate does not
   * carry. Returns empty when the reference is unknown.
   */
  Optional<OrderLookup> findByPublicRef(String publicRef);

  /** The order's current {@code PROPOSED} offer, if any (at most one exists). */
  Optional<OrderOffer> findProposedOffer(OrderId orderId);

  /**
   * Applies a status transition guarded by optimistic locking: the row is updated only when {@code
   * expectedVersion} still matches. Appends the audit events in the same statement batch.
   */
  void saveOrderTransition(
      OrderId orderId, int expectedVersion, OrderTransition transition, List<OrderEvent> events);

  /** Applies an offer status transition, stamps {@code respondedAt} when given, appends events. */
  void saveOfferTransition(
      OrderOfferId offerId,
      OfferStatus toStatus,
      @Nullable Instant respondedAt,
      List<OrderEvent> events);

  /**
   * Expires the offer only while it is still {@code PROPOSED} and appends the events; false when a
   * vendor already answered it, so a sweep never clobbers an accept or a refuse.
   */
  boolean expireOfferIfStillProposed(OrderOfferId offerId, List<OrderEvent> events);

  /**
   * Counts one more wrong handover code; locks the order when three are reached. Appends events.
   */
  int incrementCodeAttempts(
      OrderId orderId, Instant lockedAtFrom, Instant now, List<OrderEvent> events);

  /**
   * Orders whose current {@code PROPOSED} offer addresses the vendor, or that the vendor has
   * confirmed, newest first.
   */
  PageData<VendorOrderSummary> findVendorOrders(VendorId vendorId, int page, int size);

  /**
   * Vendors eligible for a fallback offer (ADR 0004): same brand and bottle size, vendor active and
   * open with the brand sellable now, not already offered this order, within {@code radiusMeters}
   * of the client. Raw prices and distance only: the price rule (ADR 0003) and the ranking are the
   * application layer's job.
   */
  List<FallbackCandidate> findFallbackCandidates(
      UUID orderId,
      UUID brandId,
      BigDecimal sizeKg,
      double latitude,
      double longitude,
      int radiusMeters,
      Instant now);

  /**
   * Replaces a refused or expired offer with the next fallback one in the caller's transaction:
   * inserts the new offer, sets the order's attempt count to the new offer's number under an
   * optimistic-lock guard on the order version, and appends the audit events.
   */
  void insertFallbackOffer(
      UUID orderId, int expectedVersion, OrderOffer newOffer, List<OrderEvent> events);

  /** Orders whose current offer is expired and still {@code PROPOSED}, oldest first. */
  List<ExpiredProposal> findExpiredProposedOffers(Instant now);

  /**
   * The columns a status transition may set. Null fields keep the stored value; booleans are
   * explicit actions.
   */
  record OrderTransition(
      OrderStatus toStatus,
      java.util.@Nullable UUID confirmedVendorId,
      @Nullable Money finalTotal,
      @Nullable Instant confirmedAt,
      @Nullable Instant startedAt,
      @Nullable Instant deliveredAt,
      @Nullable Instant clientConfirmedAt,
      @Nullable Instant closedAt,
      @Nullable String terminalReason,
      boolean freeActiveSlot) {}
}
