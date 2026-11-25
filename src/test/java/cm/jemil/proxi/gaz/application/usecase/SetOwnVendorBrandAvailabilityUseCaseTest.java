/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static cm.jemil.proxi.gaz.application.usecase.VendorBrandFixtures.NOW;
import static cm.jemil.proxi.gaz.application.usecase.VendorBrandFixtures.brand;
import static cm.jemil.proxi.gaz.application.usecase.VendorBrandFixtures.offer;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.BrandRepository;
import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.application.outbound.VendorBrandRepository;
import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityAction;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityEntry;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrand;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandId;
import cm.jemil.proxi.gaz.domain.vendorbrand.VendorBrandNotFoundException;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SetOwnVendorBrandAvailabilityUseCaseTest {

  private static final VendorId VENDOR = VendorId.generate();
  private static final Instant LATER = NOW.plusSeconds(600);

  private final BrandRepository brandRepository = mock(BrandRepository.class);
  private final VendorBrandRepository vendorBrandRepository = mock(VendorBrandRepository.class);
  private final VendorActivityLogPort activityLog = mock(VendorActivityLogPort.class);
  private final Clock clock = mock(Clock.class);
  private final SetOwnVendorBrandAvailabilityUseCase useCase =
      new SetOwnVendorBrandAvailabilityUseCase(
          brandRepository,
          vendorBrandRepository,
          activityLog,
          UnitOfWorkStubs.runningWork(),
          clock);

  private Brand tradex;
  private VendorBrand current;

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(LATER);
    tradex = brand("Tradex", true);
    when(brandRepository.findById(tradex.id())).thenReturn(Optional.of(tradex));
    current = VendorBrand.create(VENDOR, offer(tradex.id(), "12.5", 6500, 25000), NOW);
    when(vendorBrandRepository.findCurrent(VENDOR, current.id())).thenReturn(Optional.of(current));
  }

  @Test
  void execute_shouldSwitchOnUntilTheEndOfTheDayAndRecordThatItWasDefaulted() {
    var details = useCase.execute(VENDOR, current.id(), true, null);

    var updated = details.vendorBrand();
    assertThat(updated.offer().availableUntil()).isEqualTo(Instant.parse("2026-11-25T23:00:00Z"));
    assertThat(updated.offer().priceWithExchange()).isEqualTo(current.offer().priceWithExchange());
    assertThat(details.brandName()).isEqualTo(tradex.name());
    verify(vendorBrandRepository).update(updated);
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
            Map.entry("previousAvailable", true),
            Map.entry("availableUntil", "2026-11-25T23:00:00Z"),
            Map.entry("defaulted", true));
  }

  @Test
  void execute_shouldKeepAnExplicitEndAndSwitchOff() {
    var until = LATER.plusSeconds(3600);
    var on = useCase.execute(VENDOR, current.id(), true, until);
    assertThat(on.vendorBrand().offer().availableUntil()).isEqualTo(until);

    var off = useCase.execute(VENDOR, current.id(), false, until);
    assertThat(off.vendorBrand().offer().available()).isFalse();
    assertThat(off.vendorBrand().offer().availableUntil()).isNull();
  }

  @Test
  void execute_shouldReturn404ForAnOfferOfAnotherVendorOrARemovedOne() {
    var unknown = VendorBrandId.generate();

    assertThatThrownBy(() -> useCase.execute(VENDOR, unknown, true, null))
        .isInstanceOf(VendorBrandNotFoundException.class);
    verify(vendorBrandRepository, never()).update(any(VendorBrand.class));
    verifyNoInteractions(activityLog);
  }

  @Test
  void execute_shouldRejectAnEndInThePastWithoutWritingAnything() {
    var id = current.id();

    assertThatThrownBy(() -> useCase.execute(VENDOR, id, true, LATER))
        .isInstanceOf(InvalidDomainValueException.class);
    verify(vendorBrandRepository, never()).update(any(VendorBrand.class));
    verifyNoInteractions(activityLog);
  }
}
