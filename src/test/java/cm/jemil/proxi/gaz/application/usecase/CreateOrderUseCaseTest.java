/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.application.outbound.DomainEventPublisher;
import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.outbound.RateLimiter;
import cm.jemil.proxi.gaz.application.outbound.UnitOfWork;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.order.Order;
import cm.jemil.proxi.gaz.domain.shared.AddressText;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorName;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOffer;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CreateOrderUseCaseTest {

  private static final Instant NOW = Instant.parse("2026-12-09T10:00:00Z");

  private final OrderRepository orderRepository = mock(OrderRepository.class);
  private final VendorOfferRepository vendorOfferRepository = mock(VendorOfferRepository.class);
  private final VendorRepository vendorRepository = mock(VendorRepository.class);
  private final Configurations configurations = mock(Configurations.class);
  private final RateLimiter rateLimiter = mock(RateLimiter.class);
  private final Clock clock = mock(Clock.class);
  private final DomainEventPublisher eventPublisher = mock(DomainEventPublisher.class);
  private final UnitOfWork unitOfWork = new DirectUnitOfWork();
  private final CreateOrderUseCase useCase =
      new CreateOrderUseCase(
          orderRepository,
          vendorOfferRepository,
          vendorRepository,
          configurations,
          rateLimiter,
          clock,
          unitOfWork,
          eventPublisher);

  private Vendor vendor;
  private VendorOffer offer;

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(NOW);
    when(configurations.orderOfferTtlSeconds()).thenReturn(600L);
    when(configurations.orderCreateRateLimitPerIpPerHour()).thenReturn(10);
    when(configurations.orderCreateRateLimitPerPhonePerHour()).thenReturn(5);
    when(rateLimiter.allow(anyString(), anyInt(), anyInt())).thenReturn(true);
    when(orderRepository.reserveActiveSlot(any())).thenReturn(1);
    vendor =
        Vendor.of(
            UserId.generate(),
            VendorName.from("Order Vendor"),
            PhoneNumber.from("+237699067001"),
            GeoPoint.of(4.05, 9.70),
            AddressText.from("Akwa"),
            false,
            DeliveryFeeType.from("FIXED"),
            Money.fcfa(500),
            true);
    vendor.changeOpenStatus(true);
    offer =
        VendorOffer.reconstitute(
            VendorOfferId.generate(),
            vendor.getId(),
            new OfferTerms(
                cm.jemil.proxi.gaz.domain.brand.BrandId.generate(),
                BottleSize.of(new BigDecimal("12.5")),
                Price.fcfa(6500),
                Price.fcfa(25000),
                true,
                NOW.plus(Duration.ofHours(1))),
            CreatedAt.from(NOW.minusSeconds(600)),
            NOW.minusSeconds(600),
            null);
    when(vendorOfferRepository.findCurrentById(offer.id())).thenReturn(offer);
    when(vendorRepository.findById(vendor.getId())).thenReturn(vendor);
  }

  @Test
  void execute_createsOrderOfferAndPublishesOnlyAfterTransactionWorkCompletes() {
    var response = useCase.execute(command(6500));

    assertThat(response.publicRef()).matches("[0-9A-HJKMNP-TV-Z]{6,8}");
    assertThat(response.trackingToken()).hasSizeGreaterThanOrEqualTo(32);
    assertThat(response.total()).isEqualTo(Money.fcfa(6500));
    var orderCaptor = ArgumentCaptor.forClass(Order.class);
    verify(orderRepository).insert(orderCaptor.capture(), any(), any());
    assertThat(orderCaptor.getValue().trackingTokenHash().value())
        .isNotEqualTo(response.trackingToken());
    verify(eventPublisher).publishOfferCreatedEvent(any());
  }

  @Test
  void execute_rejectsStalePriceWithoutWritingOrPublishing() {
    assertThatThrownBy(() -> useCase.execute(command(7000)))
        .isInstanceOfSatisfying(
            cm.jemil.proxi.gaz.domain.order.PriceChangedException.class,
            exception -> assertThat(exception.currentQuote().total()).isEqualTo(Money.fcfa(6500)));

    verify(orderRepository, never()).insert(any(), any(), any());
    verifyNoInteractions(eventPublisher);
  }

  private CreateOrderUseCase.Command command(int quotedTotal) {
    return new CreateOrderUseCase.Command(
        "198.51.100.7",
        PhoneNumber.from("+237699067002"),
        offer.id(),
        true,
        true,
        null,
        null,
        Money.fcfa(quotedTotal));
  }

  private static final class DirectUnitOfWork implements UnitOfWork {
    @Override
    public <T> T inTransaction(java.util.function.Supplier<T> work) {
      return work.get();
    }
  }
}
