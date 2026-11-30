/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoractivity;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class VendorActivityEntryTest {

  private static final VendorId VENDOR = VendorId.generate();
  private static final CreatedAt NOW = CreatedAt.from(Instant.parse("2026-11-25T10:00:00Z"));

  @Test
  void openStatus_shouldRecordTheNewAndPreviousValueWithoutATarget() {
    var entry = VendorActivityEntry.openStatus(VENDOR, false, true, NOW);

    assertThat(entry.vendorId()).isEqualTo(VENDOR);
    assertThat(entry.action()).isEqualTo(VendorActivityAction.VENDOR_OPEN_STATUS_CHANGED);
    assertThat(entry.targetId()).isNull();
    assertThat(entry.createdAt()).isEqualTo(NOW);
    assertThat(entry.metadata().values())
        .containsOnly(Map.entry("isOpenNow", true), Map.entry("previousOpenNow", false));
  }

  @Test
  void availability_shouldRecordTheOfferTheEndAndWhetherItWasDefaulted() {
    var offer = UUID.randomUUID();
    var until = Instant.parse("2026-11-25T23:00:00Z");

    var entry = VendorActivityEntry.availability(VENDOR, offer, false, true, until, true, NOW);

    assertThat(entry.action()).isEqualTo(VendorActivityAction.VENDOR_AVAILABILITY_CHANGED);
    assertThat(entry.targetId()).isEqualTo(offer);
    assertThat(entry.metadata().values())
        .containsOnly(
            Map.entry("isAvailable", true),
            Map.entry("previousAvailable", false),
            Map.entry("availableUntil", "2026-11-25T23:00:00Z"),
            Map.entry("defaulted", true));
  }

  @Test
  void availability_shouldOmitTheEndWhenSwitchedOff() {
    var entry =
        VendorActivityEntry.availability(VENDOR, UUID.randomUUID(), true, false, null, false, NOW);

    assertThat(entry.metadata().values()).doesNotContainKey("availableUntil");
  }

  @Test
  void metadata_shouldRejectKeysOutsideTheAllowlistAndWrongTypes() {
    var phone = Map.<String, Object>of("phone", "+237699000000");
    var notABoolean = Map.<String, Object>of("isOpenNow", "yes");
    var notAnInstant = Map.<String, Object>of("availableUntil", "tonight");

    assertThatThrownBy(() -> VendorActivityMetadata.of(phone))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> VendorActivityMetadata.of(notABoolean))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> VendorActivityMetadata.of(notAnInstant))
        .isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void constructor_shouldRejectMissingParts() {
    var id = UUID.randomUUID();
    var action = VendorActivityAction.VENDOR_OPEN_STATUS_CHANGED;
    var metadata = VendorActivityMetadata.of(Map.of());

    assertThatThrownBy(() -> new VendorActivityEntry(null, VENDOR, action, null, metadata, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new VendorActivityEntry(id, null, action, null, metadata, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new VendorActivityEntry(id, VENDOR, null, null, metadata, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new VendorActivityEntry(id, VENDOR, action, null, null, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new VendorActivityEntry(id, VENDOR, action, null, metadata, null))
        .isInstanceOf(InvalidDomainValueException.class);
  }
}
