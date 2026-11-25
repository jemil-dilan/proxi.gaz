/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class VendorBrandTest {

  private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");
  private static final VendorId VENDOR = VendorId.generate();
  private static final BrandId BRAND = BrandId.generate();

  private static VendorBrandOffer offer(
      int withExchange, int withoutExchange, boolean available, Instant until) {
    return new VendorBrandOffer(
        BRAND,
        BottleSize.of(new BigDecimal("12.5")),
        Price.fcfa(withExchange),
        Price.fcfa(withoutExchange),
        available,
        until);
  }

  @Test
  void create_shouldStampBothTimestampsWithNow() {
    var link = VendorBrand.create(VENDOR, offer(6500, 25000, true, NOW.plusSeconds(60)), NOW);

    assertThat(link.vendorId()).isEqualTo(VENDOR);
    assertThat(link.createdAt().value()).isEqualTo(NOW);
    assertThat(link.updatedAt()).isEqualTo(NOW);
  }

  @Test
  void create_shouldRequireAFutureAvailableUntilWhenAvailable() {
    var missing = offer(6500, 25000, true, null);
    var past = offer(6500, 25000, true, NOW.minusSeconds(1));
    var now = offer(6500, 25000, true, NOW);

    assertThatThrownBy(() -> VendorBrand.create(VENDOR, missing, NOW))
        .isInstanceOf(InvalidDomainValueException.class)
        .hasMessageContaining("availableUntil");
    assertThatThrownBy(() -> VendorBrand.create(VENDOR, past, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> VendorBrand.create(VENDOR, now, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThat(VendorBrand.create(VENDOR, offer(6500, 25000, true, NOW.plusMillis(1)), NOW))
        .isNotNull();
  }

  @Test
  void offer_shouldDropAvailableUntilWhenUnavailable() {
    var unavailable = offer(6500, 25000, false, NOW.minus(Duration.ofDays(1)));

    assertThat(unavailable.availableUntil()).isNull();
    assertThat(VendorBrand.create(VENDOR, unavailable, NOW).offer().availableUntil()).isNull();
  }

  @Test
  void replace_shouldKeepIdentityAndCreationAndValidateTheNewOffer() {
    var link = VendorBrand.create(VENDOR, offer(6500, 25000, false, null), NOW);
    var later = NOW.plus(Duration.ofHours(1));

    var replaced = link.replace(offer(7000, 26000, true, later.plusSeconds(60)), later);

    assertThat(replaced.id()).isEqualTo(link.id());
    assertThat(replaced.createdAt()).isEqualTo(link.createdAt());
    assertThat(replaced.updatedAt()).isEqualTo(later);
    assertThat(replaced.offer().priceWithExchange()).isEqualTo(Price.fcfa(7000));
    var stale = offer(7000, 26000, true, NOW);
    assertThatThrownBy(() -> link.replace(stale, later))
        .isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void warnings_shouldFlagAPriceWithoutExchangeThatIsNotHigher() {
    assertThat(offer(6500, 25000, false, null).warnings()).isEmpty();
    assertThat(offer(6500, 6500, false, null).warnings())
        .containsExactly(VendorBrandWarning.PRICE_WITHOUT_EXCHANGE_NOT_HIGHER);
    assertThat(offer(7000, 6500, false, null).warnings())
        .containsExactly(VendorBrandWarning.PRICE_WITHOUT_EXCHANGE_NOT_HIGHER);
  }

  @Test
  void changesTo_shouldListTheChangedFieldNamesInContractOrder() {
    var until = NOW.plusSeconds(60);
    var before = offer(6500, 25000, true, until);
    var after =
        new VendorBrandOffer(
            BrandId.generate(),
            BottleSize.of(new BigDecimal("12.50")),
            Price.fcfa(7000),
            Price.fcfa(25000),
            true,
            until.plusSeconds(1));

    assertThat(before.changesTo(before)).isEmpty();
    assertThat(before.changesTo(after))
        .containsExactly("brandId", "priceWithExchange", "availableUntil");
    assertThat(before.changesTo(offer(6500, 25000, false, null)))
        .containsExactly("isAvailable", "availableUntil");
  }

  @Test
  void constructor_shouldRejectMissingParts() {
    var id = VendorBrandId.generate();
    var offer = offer(6500, 25000, false, null);
    var created = CreatedAt.from(NOW);

    assertThatThrownBy(() -> new VendorBrand(null, VENDOR, offer, created, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new VendorBrand(id, null, offer, created, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new VendorBrand(id, VENDOR, null, created, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new VendorBrand(id, VENDOR, offer, null, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> new VendorBrand(id, VENDOR, offer, created, null))
        .isInstanceOf(InvalidDomainValueException.class);
    var size = BottleSize.of(BigDecimal.TEN);
    var price = Price.fcfa(1);
    assertThatThrownBy(() -> new VendorBrandOffer(null, size, price, price, false, null))
        .isInstanceOf(InvalidDomainValueException.class);
  }
}
