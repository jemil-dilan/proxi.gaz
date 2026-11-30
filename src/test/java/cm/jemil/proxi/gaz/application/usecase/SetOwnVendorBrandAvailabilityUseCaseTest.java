/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static cm.jemil.proxi.gaz.application.usecase.VendorOfferFixtures.NOW;
import static cm.jemil.proxi.gaz.application.usecase.VendorOfferFixtures.offer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.application.outbound.VendorOfferRepository;
import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityAction;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityEntry;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOffer;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferId;
import cm.jemil.proxi.gaz.domain.vendoroffer.VendorOfferNotFoundException;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SetOwnVendorBrandAvailabilityUseCaseTest {

  private static final VendorId VENDOR = VendorId.generate();
  private static final Instant LATER = NOW.plusSeconds(600);

  private final VendorOfferRepository vendorOfferRepository = mock(VendorOfferRepository.class);
  private final VendorActivityLogPort activityLog = mock(VendorActivityLogPort.class);
  private final Clock clock = mock(Clock.class);
  private final SetOwnVendorBrandAvailabilityUseCase useCase =
      new SetOwnVendorBrandAvailabilityUseCase(
          vendorOfferRepository, activityLog, UnitOfWorkStubs.runningWork(), clock);

  private VendorOffer current;
  private OfferTerms before;

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(LATER);
    current = VendorOffer.create(VENDOR, offer(BrandId.generate(), "12.5", 6500, 25000), NOW);
    before = current.terms();
    when(vendorOfferRepository.findCurrent(VENDOR, current.id())).thenReturn(current);
  }

  @Test
  void execute_shouldSwitchOnUntilTheEndOfTheDayAndRecordThatItWasDefaulted() {
    useCase.execute(VENDOR, current.id(), true, null);

    assertThat(current.terms().availableUntil()).isEqualTo(Instant.parse("2026-11-25T23:00:00Z"));
    assertThat(current.terms().priceWithExchange()).isEqualTo(before.priceWithExchange());
    verify(vendorOfferRepository).update(current);
    var captor = ArgumentCaptor.forClass(VendorActivityEntry.class);
    verify(activityLog).record(captor.capture());
    var entry = captor.getValue();
    assertThat(entry.vendorId()).isEqualTo(VENDOR);
    assertThat(entry.action()).isEqualTo(VendorActivityAction.VENDOR_AVAILABILITY_CHANGED);
    assertThat(entry.targetId()).isEqualTo(current.id().value());
    assertThat(entry.createdAt().value()).isEqualTo(LATER);
    assertThat(entry.metadata().values())
        .containsOnly(
            Map.entry("isAvailable", true),
            Map.entry("previousAvailable", before.available()),
            Map.entry("availableUntil", "2026-11-25T23:00:00Z"),
            Map.entry("defaulted", true));
  }

  @Test
  void execute_shouldKeepAnExplicitEndAndSwitchOff() {
    var until = LATER.plusSeconds(3600);

    useCase.execute(VENDOR, current.id(), true, until);
    assertThat(current.terms().availableUntil()).isEqualTo(until);

    useCase.execute(VENDOR, current.id(), false, until);
    assertThat(current.terms().available()).isFalse();
    assertThat(current.terms().availableUntil()).isNull();
  }

  @Test
  void execute_shouldReturn404ForAnOfferOfAnotherVendorOrARemovedOne() {
    var unknown = VendorOfferId.generate();
    when(vendorOfferRepository.findCurrent(VENDOR, unknown))
        .thenThrow(new VendorOfferNotFoundException());

    assertThatThrownBy(() -> useCase.execute(VENDOR, unknown, true, null))
        .isInstanceOf(VendorOfferNotFoundException.class);
    verify(vendorOfferRepository, never()).update(any(VendorOffer.class));
    verifyNoInteractions(activityLog);
  }

  @Test
  void execute_shouldRejectAnEndInThePastWithoutWritingAnything() {
    var id = current.id();

    assertThatThrownBy(() -> useCase.execute(VENDOR, id, true, LATER))
        .isInstanceOf(InvalidDomainValueException.class);
    verify(vendorOfferRepository, never()).update(any(VendorOffer.class));
    verifyNoInteractions(activityLog);
  }
}
