/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.application.outbound.DomainEventPublisher;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.RateLimiter;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.RateLimitedException;
import cm.jemil.proxi.gaz.domain.order.ConfirmationCode;
import cm.jemil.proxi.gaz.domain.order.OfferCreatedEvent;
import cm.jemil.proxi.gaz.domain.order.OfferStatus;
import cm.jemil.proxi.gaz.domain.order.Order;
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderId;
import cm.jemil.proxi.gaz.domain.order.OrderOffer;
import cm.jemil.proxi.gaz.domain.order.OrderOfferId;
import cm.jemil.proxi.gaz.domain.order.OrderStatus;
import cm.jemil.proxi.gaz.domain.order.PriceChangedException;
import cm.jemil.proxi.gaz.domain.order.PublicOrderReference;
import cm.jemil.proxi.gaz.domain.order.TrackingToken;
import cm.jemil.proxi.gaz.domain.pricing.PriceCalculator;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.vendoroffer.Availability;
import cm.jemil.proxi.gaz.domain.vendoroffer.BrandUnavailableException;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;

/** Creates an order and its first offer from the same current quote (PXG-022). */
@RequiredArgsConstructor
public class CreateOrderUseCase {

  private static final int RATE_WINDOW_SECONDS = 60 * 60;

  private final OrderRepository orderRepository;
  private final VendorOfferRepository vendorOfferRepository;
  private final VendorRepository vendorRepository;
  private final Configurations configurations;
  private final RateLimiter rateLimiter;
  private final Clock clock;
  private final UnitOfWork unitOfWork;
  private final DomainEventPublisher domainEventPublisher;

  public Response execute(Command command) {
    var created = unitOfWork.inTransaction(() -> createInsideTransaction(command));
    domainEventPublisher.publishOfferCreatedEvent(created.event());
    return created.response();
  }

  private Created createInsideTransaction(Command command) {
    requireDeliveryDetails(command);
    enforceRateLimits(command);

    var activeSlot = orderRepository.reserveActiveSlot(command.clientPhone());
    var offer = vendorOfferRepository.findCurrentById(command.brandLinkId());
    var vendor = vendorRepository.findById(offer.vendorId());
    var now = clock.now();
    if (!Availability.of(vendor, offer).isCurrentlyAvailable(now)) {
      throw new BrandUnavailableException();
    }

    var price =
        PriceCalculator.quote(
            offer.terms(),
            vendor.getDeliveryFeeType(),
            vendor.getDeliveryFeeAmount(),
            command.hasEmptyBottle(),
            command.isPickup());
    if (!price.total().equals(command.quotedTotal())) {
      throw new PriceChangedException(
          offer.id(), command.hasEmptyBottle(), command.isPickup(), price, now);
    }

    var orderId = OrderId.generate();
    var offerId = OrderOfferId.generate();
    var trackingToken = TrackingToken.generate();
    var order =
        new Order(
            orderId,
            PublicOrderReference.generate(),
            trackingToken.sha256Hash(),
            command.clientPhone(),
            command.clientLocation(),
            command.clientLandmark(),
            command.hasEmptyBottle(),
            command.isPickup(),
            OrderStatus.EN_ATTENTE,
            offer.vendorId(),
            offer.id(),
            offer.terms().brandId(),
            offer.terms().size(),
            price.unitPrice(),
            price.deliveryFee(),
            price.total(),
            ConfirmationCode.generate(),
            activeSlot,
            now,
            0);
    var orderOffer =
        new OrderOffer(
            offerId,
            orderId,
            offer.vendorId(),
            offer.id(),
            OfferStatus.PROPOSED,
            1,
            price,
            now,
            now.plus(Duration.ofSeconds(configurations.orderOfferTtlSeconds())));
    var events =
        List.of(
            new OrderEvent(
                UUID.randomUUID(),
                orderId,
                null,
                OrderEvent.Type.ORDER_CREATED,
                null,
                OrderStatus.EN_ATTENTE.name(),
                OrderEvent.ActorType.CLIENT,
                null,
                java.util.Map.of(),
                now),
            new OrderEvent(
                UUID.randomUUID(),
                orderId,
                offerId,
                OrderEvent.Type.OFFER_CREATED,
                null,
                OfferStatus.PROPOSED.name(),
                OrderEvent.ActorType.SYSTEM,
                null,
                java.util.Map.of(),
                now));
    orderRepository.insert(order, orderOffer, events);

    return new Created(
        new Response(
            order.publicRef().value(), trackingToken.value(), price.total(), order.isPickup()),
        new OfferCreatedEvent(orderId, offerId, offer.vendorId(), orderOffer.expiresAt()));
  }

  private void requireDeliveryDetails(Command command) {
    if (!command.isPickup()
        && (command.clientLocation() == null
            || command.clientLandmark() == null
            || command.clientLandmark().trim().length() < 3
            || command.clientLandmark().trim().length() > 200)) {
      throw new InvalidDomainValueException(
          "delivery orders require a location and a landmark between 3 and 200 characters");
    }
  }

  private void enforceRateLimits(Command command) {
    var ipKey = "order:create:ip:" + command.clientIp();
    if (!rateLimiter.allow(
        ipKey, configurations.orderCreateRateLimitPerIpPerHour(), RATE_WINDOW_SECONDS)) {
      throw new RateLimitedException(rateLimiter.getRetryAfterSeconds(ipKey));
    }
    var phoneKey = "order:create:phone:" + command.clientPhone().value();
    if (!rateLimiter.allow(
        phoneKey, configurations.orderCreateRateLimitPerPhonePerHour(), RATE_WINDOW_SECONDS)) {
      throw new RateLimitedException(rateLimiter.getRetryAfterSeconds(phoneKey));
    }
  }

  public record Command(
      String clientIp,
      PhoneNumber clientPhone,
      VendorOfferId brandLinkId,
      boolean hasEmptyBottle,
      boolean isPickup,
      @Nullable GeoPoint clientLocation,
      @Nullable String clientLandmark,
      Money quotedTotal) {}

  public record Response(String publicRef, String trackingToken, Money total, boolean isPickup) {}

  private record Created(Response response, OfferCreatedEvent event) {}
}
