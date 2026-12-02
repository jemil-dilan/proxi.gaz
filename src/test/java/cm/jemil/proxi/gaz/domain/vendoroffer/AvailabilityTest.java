/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import static cm.jemil.proxi.gaz.domain.vendoroffer.AvailabilityCases.NOW;
import static org.assertj.core.api.Assertions.assertThat;

import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.AddressText;
import cm.jemil.proxi.gaz.domain.shared.GeoPoint;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import cm.jemil.proxi.gaz.domain.shared.UserId;
import cm.jemil.proxi.gaz.domain.vendor.Vendor;
import cm.jemil.proxi.gaz.domain.vendor.VendorName;
import java.math.BigDecimal;
import java.time.Duration;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

class AvailabilityTest {

  static List<AvailabilityCases.Case> cases() {
    return AvailabilityCases.all();
  }

  @ParameterizedTest(name = "{0}")
  @MethodSource("cases")
  void isCurrentlyAvailable_shouldFollowTheTruthTable(AvailabilityCases.Case c) {
    var availability =
        new Availability(
            c.vendorActive(), c.vendorOpenNow(), c.offerAvailable(), c.until().value());

    assertThat(availability.isCurrentlyAvailable(NOW)).isEqualTo(c.expected());
  }

  @Test
  void truthTable_shouldCoverEveryCombinationWithExactlyOneSellableCase() {
    assertThat(cases()).hasSize(32).doesNotHaveDuplicates();
    assertThat(cases()).filteredOn(AvailabilityCases.Case::expected).hasSize(1);
  }

  @Test
  void isCurrentlyAvailable_shouldFlipWhenTimeReachesTheEndWithoutAnyWrite() {
    var until = NOW.plus(Duration.ofHours(1));
    var availability = new Availability(true, true, true, until);

    assertThat(availability.isCurrentlyAvailable(until.minusNanos(1))).isTrue();
    assertThat(availability.isCurrentlyAvailable(until)).isFalse();
    assertThat(availability.isCurrentlyAvailable(until.plusSeconds(1))).isFalse();
  }

  @Test
  void of_shouldReadTheVendorAndOfferFlags() {
    var vendor =
        Vendor.of(
            UserId.generate(),
            VendorName.from("Rule Vendor"),
            PhoneNumber.from("+237699017001"),
            GeoPoint.of(4.05, 9.70),
            AddressText.from("Akwa"),
            false,
            null,
            null,
            true);
    vendor.changeOpenStatus(true);
    var until = NOW.plus(Duration.ofHours(2));
    var offer =
        VendorOffer.create(
            vendor.getId(),
            new OfferTerms(
                BrandId.generate(),
                BottleSize.of(BigDecimal.TEN),
                Price.fcfa(5000),
                Price.fcfa(20000),
                true,
                until),
            NOW);

    var availability = Availability.of(vendor, offer);

    assertThat(availability).isEqualTo(new Availability(true, true, true, until));
    vendor.changeOpenStatus(false);
    assertThat(Availability.of(vendor, offer).isCurrentlyAvailable(NOW)).isFalse();
  }
}
