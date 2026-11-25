/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import cm.jemil.proxi.gaz.application.outbound.Clock;
import cm.jemil.proxi.gaz.application.outbound.VendorActivityLogPort;
import cm.jemil.proxi.gaz.application.outbound.VendorRepository;
import cm.jemil.proxi.gaz.domain.shared.AddressText;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorName;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityAction;
import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityEntry;
import java.time.Instant;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SetVendorOpenStatusUseCaseTest {

  private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");

  private final VendorRepository vendorRepository = mock(VendorRepository.class);
  private final VendorActivityLogPort activityLog = mock(VendorActivityLogPort.class);
  private final Clock clock = mock(Clock.class);
  private final SetVendorOpenStatusUseCase useCase =
      new SetVendorOpenStatusUseCase(
          vendorRepository, activityLog, UnitOfWorkStubs.runningWork(), clock);

  private Vendor vendor;

  @BeforeEach
  void setUp() {
    when(clock.now()).thenReturn(NOW);
    vendor =
        Vendor.of(
            UserId.generate(),
            VendorName.from("Open Vendor"),
            PhoneNumber.from("+237699065001"),
            GeoPoint.of(4.05, 9.70),
            AddressText.from("Akwa"),
            false,
            null,
            null,
            true);
    when(vendorRepository.findById(vendor.getId())).thenReturn(vendor);
  }

  @Test
  void execute_shouldOpenTheShopAndRecordTheChange() {
    var openNow = useCase.execute(vendor.getId(), true);

    assertThat(openNow).isTrue();
    assertThat(vendor.isOpenNow()).isTrue();
    verify(vendorRepository).update(vendor);
    var captor = ArgumentCaptor.forClass(VendorActivityEntry.class);
    verify(activityLog).record(captor.capture());
    var entry = captor.getValue();
    assertThat(entry.vendorId()).isEqualTo(vendor.getId());
    assertThat(entry.action()).isEqualTo(VendorActivityAction.VENDOR_OPEN_STATUS_CHANGED);
    assertThat(entry.createdAt().value()).isEqualTo(NOW);
    assertThat(entry.metadata().values())
        .containsOnly(Map.entry("isOpenNow", true), Map.entry("previousOpenNow", false));
  }

  @Test
  void execute_shouldRecordAReconfirmationOfTheSameValue() {
    useCase.execute(vendor.getId(), false);

    var captor = ArgumentCaptor.forClass(VendorActivityEntry.class);
    verify(activityLog).record(captor.capture());
    assertThat(captor.getValue().metadata().values())
        .containsOnly(Map.entry("isOpenNow", false), Map.entry("previousOpenNow", false));
  }
}
