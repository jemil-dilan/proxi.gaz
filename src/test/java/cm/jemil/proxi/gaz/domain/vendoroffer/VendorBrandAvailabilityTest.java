/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class VendorBrandAvailabilityTest {

  private static final Instant CREATED = Instant.parse("2026-11-25T07:00:00Z");
  private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");

  private final VendorBrand offOffer =
      VendorBrand.create(
          VendorId.generate(),
          new VendorBrandOffer(
              BrandId.generate(),
              BottleSize.of(new BigDecimal("12.5")),
              Price.fcfa(6500),
              Price.fcfa(25000),
              false,
              null),
          CREATED);

  @Test
  void switchAvailability_shouldKeepBrandSizeAndPricesAndStampTheUpdate() {
    var until = NOW.plusSeconds(7200);

    var switched = offOffer.switchAvailability(true, until, NOW);

    var offer = switched.offer();
    assertThat(offer.available()).isTrue();
    assertThat(offer.availableUntil()).isEqualTo(until);
    assertThat(offer.brandId()).isEqualTo(offOffer.offer().brandId());
    assertThat(offer.size()).isEqualTo(offOffer.offer().size());
    assertThat(offer.priceWithExchange()).isEqualTo(offOffer.offer().priceWithExchange());
    assertThat(offer.priceWithoutExchange()).isEqualTo(offOffer.offer().priceWithoutExchange());
    assertThat(switched.id()).isEqualTo(offOffer.id());
    assertThat(switched.createdAt()).isEqualTo(offOffer.createdAt());
    assertThat(switched.updatedAt()).isEqualTo(NOW);
  }

  @Test
  void switchAvailability_shouldDefaultToTheEndOfTheDayInDoualaWhenSwitchedOnWithoutAnEnd() {
    var switched = offOffer.switchAvailability(true, null, NOW);

    assertThat(switched.offer().availableUntil()).isEqualTo(Instant.parse("2026-11-25T23:00:00Z"));
  }

  @Test
  void switchAvailability_shouldRejectAnEndThatIsNotInTheFuture() {
    assertThatThrownBy(() -> offOffer.switchAvailability(true, NOW, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void switchAvailability_shouldDropTheEndWhenSwitchedOff() {
    var on = offOffer.switchAvailability(true, null, NOW);

    var off = on.switchAvailability(false, NOW.plusSeconds(60), NOW);

    assertThat(off.offer().available()).isFalse();
    assertThat(off.offer().availableUntil()).isNull();
  }
}
