/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.Configurations;
import cm.jemil.proxi.gaz.application.outbound.RateLimiter;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.RateLimitedException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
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
import cm.jemil.proxi.gaz.domain.vendoroffer.BrandUnavailableException;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOffer;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferNotFoundException;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class QuoteUseCaseTest {

  private static final Instant NOW = Instant.parse("2026-11-25T12:00:00Z");
  private static final String IP = "198.51.100.7";

  private final VendorOfferRepository vendorOfferRepository = mock(VendorOfferRepository.class);
  private final VendorRepository vendorRepository = mock(VendorRepository.class);
  private final Configurations configurations = mock(Configurations.class);
  private final RateLimiter rateLimiter = mock(RateLimiter.class);
  private final Clock clock = mock(Clock.class);
  private final QuoteUseCase useCase =
      new QuoteUseCase(vendorOfferRepository, vendorRepository, configurations, rateLimiter, clock);

  private Vendor vendor;
  private VendorOffer offer;

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(NOW);
    when(configurations.nearbyRateLimitPerMinute()).thenReturn(100);
    when(rateLimiter.allow(anyString(), anyInt(), anyInt())).thenReturn(true);
    vendor =
        Vendor.of(
            UserId.generate(),
            VendorName.from("Quote Vendor"),
            PhoneNumber.from("+237699067001"),
            GeoPoint.of(4.05, 9.70),
            AddressText.from("Akwa"),
            false,
            DeliveryFeeType.from("FIXED"),
            Money.fcfa(500),
            true);
    vendor.changeOpenStatus(true);
    offer = offerUntil(NOW.plus(Duration.ofHours(1)));
    when(vendorOfferRepository.findCurrentById(offer.id())).thenReturn(offer);
    when(vendorRepository.findById(vendor.getId())).thenReturn(vendor);
  }

  private VendorOffer offerUntil(Instant until) {
    return VendorOffer.reconstitute(
        VendorOfferId.generate(),
        vendor.getId(),
        new OfferTerms(
            BrandId.generate(),
            BottleSize.of(new BigDecimal("12.5")),
            Price.fcfa(6500),
            Price.fcfa(25000),
            true,
            until),
        CreatedAt.from(NOW.minusSeconds(3600)),
        NOW.minusSeconds(3600),
        null);
  }

  @Test
  void execute_shouldPriceASellableOfferAtTheClockNowWithoutWriting() {
    var quote = useCase.execute(new QuoteUseCase.Query(IP, offer.id(), true, false));

    assertThat(quote.unitPrice()).isEqualTo(Money.fcfa(6500));
    assertThat(quote.deliveryFee()).isEqualTo(Money.fcfa(500));
    assertThat(quote.total()).isEqualTo(Money.fcfa(7000));
    assertThat(quote.quotedAt()).isEqualTo(NOW);
    verify(rateLimiter).allow("quote:" + IP, 100, 60);
    verify(vendorOfferRepository).findCurrentById(offer.id());
    verify(vendorRepository).findById(vendor.getId());
    verifyNoMoreInteractions(vendorOfferRepository, vendorRepository);
  }

  @Test
  void execute_shouldChargeNoDeliveryForPickup() {
    var quote = useCase.execute(new QuoteUseCase.Query(IP, offer.id(), false, true));

    assertThat(quote.unitPrice()).isEqualTo(Money.fcfa(25000));
    assertThat(quote.total()).isEqualTo(Money.fcfa(25000));
  }

  @Test
  void execute_shouldReturn404ForAnUnknownOrRemovedOffer() {
    var unknown = VendorOfferId.generate();
    when(vendorOfferRepository.findCurrentById(unknown))
        .thenThrow(new VendorOfferNotFoundException());
    var query = new QuoteUseCase.Query(IP, unknown, true, false);

    assertThatThrownBy(() -> useCase.execute(query))
        .isInstanceOf(VendorOfferNotFoundException.class);
  }

  @Test
  void execute_shouldRefuseAnOfferThatCannotBeSoldNow() {
    var expired = offerUntil(NOW);
    when(vendorOfferRepository.findCurrentById(expired.id())).thenReturn(expired);
    var expiredQuery = new QuoteUseCase.Query(IP, expired.id(), true, false);
    assertThatThrownBy(() -> useCase.execute(expiredQuery))
        .isInstanceOf(BrandUnavailableException.class);

    vendor.changeOpenStatus(false);
    var closedQuery = new QuoteUseCase.Query(IP, offer.id(), true, false);
    assertThatThrownBy(() -> useCase.execute(closedQuery))
        .isInstanceOf(BrandUnavailableException.class);

    vendor.changeOpenStatus(true);
    vendor.deactivate();
    assertThatThrownBy(() -> useCase.execute(closedQuery))
        .isInstanceOf(BrandUnavailableException.class);
  }

  @Test
  void execute_shouldRefuseAClientOverTheLimit() {
    when(rateLimiter.allow("quote:" + IP, 100, 60)).thenReturn(false);
    when(rateLimiter.getRetryAfterSeconds("quote:" + IP)).thenReturn(9);
    var query = new QuoteUseCase.Query(IP, offer.id(), true, false);

    assertThatThrownBy(() -> useCase.execute(query))
        .isInstanceOfSatisfying(
            RateLimitedException.class, e -> assertThat(e.getRetryAfterSeconds()).isEqualTo(9));
    verifyNoInteractions(vendorOfferRepository, vendorRepository);
  }
}
