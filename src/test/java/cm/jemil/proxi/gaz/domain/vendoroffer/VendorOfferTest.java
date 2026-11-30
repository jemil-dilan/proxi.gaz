/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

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

class VendorOfferTest {

  private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");
  private static final VendorId VENDOR = VendorId.generate();
  private static final BrandId BRAND = BrandId.generate();

  private static OfferTerms offer(
      int withExchange, int withoutExchange, boolean available, Instant until) {
    return new OfferTerms(
        BRAND,
        BottleSize.of(new BigDecimal("12.5")),
        Price.fcfa(withExchange),
        Price.fcfa(withoutExchange),
        available,
        until);
  }

  @Test
  void create_shouldStampBothTimestampsWithNow() {
    var link = VendorOffer.create(VENDOR, offer(6500, 25000, true, NOW.plusSeconds(60)), NOW);

    assertThat(link.vendorId()).isEqualTo(VENDOR);
    assertThat(link.createdAt().value()).isEqualTo(NOW);
    assertThat(link.updatedAt()).isEqualTo(NOW);
  }

  @Test
  void create_shouldRequireAFutureAvailableUntilWhenAvailable() {
    var missing = offer(6500, 25000, true, null);
    var past = offer(6500, 25000, true, NOW.minusSeconds(1));
    var now = offer(6500, 25000, true, NOW);

    assertThatThrownBy(() -> VendorOffer.create(VENDOR, missing, NOW))
        .isInstanceOf(InvalidDomainValueException.class)
        .hasMessageContaining("availableUntil");
    assertThatThrownBy(() -> VendorOffer.create(VENDOR, past, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> VendorOffer.create(VENDOR, now, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThat(VendorOffer.create(VENDOR, offer(6500, 25000, true, NOW.plusMillis(1)), NOW))
        .isNotNull();
  }

  @Test
  void offer_shouldDropAvailableUntilWhenUnavailable() {
    var unavailable = offer(6500, 25000, false, NOW.minus(Duration.ofDays(1)));

    assertThat(unavailable.availableUntil()).isNull();
    assertThat(VendorOffer.create(VENDOR, unavailable, NOW).terms().availableUntil()).isNull();
  }

  @Test
  void replace_shouldKeepIdentityAndCreationAndValidateTheNewOffer() {
    var link = VendorOffer.create(VENDOR, offer(6500, 25000, false, null), NOW);
    var later = NOW.plus(Duration.ofHours(1));

    var id = link.id();
    var created = link.createdAt();
    var before = link.terms();

    link.replace(offer(7000, 26000, true, later.plusSeconds(60)), later);

    assertThat(link.id()).isEqualTo(id);
    assertThat(link.createdAt()).isEqualTo(created);
    assertThat(link.updatedAt()).isEqualTo(later);
    assertThat(link.terms().priceWithExchange()).isEqualTo(Price.fcfa(7000));
    assertThat(before.priceWithExchange()).isEqualTo(Price.fcfa(6500));
    var stale = offer(7000, 26000, true, NOW);
    assertThatThrownBy(() -> link.replace(stale, later))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThat(link.terms().priceWithExchange()).isEqualTo(Price.fcfa(7000));
  }

  @Test
  void remove_shouldSwitchTheOfferOffStampItAndFreezeIt() {
    var link = VendorOffer.create(VENDOR, offer(6500, 25000, true, NOW.plusSeconds(600)), NOW);
    var later = NOW.plusSeconds(60);

    link.remove(later);

    assertThat(link.isRemoved()).isTrue();
    assertThat(link.deletedAt()).contains(later);
    assertThat(link.updatedAt()).isEqualTo(later);
    assertThat(link.terms().available()).isFalse();
    assertThat(link.terms().availableUntil()).isNull();
    var terms = offer(7000, 26000, false, null);
    assertThatThrownBy(() -> link.replace(terms, later))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> link.remove(later)).isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void equality_shouldFollowTheIdNotTheTerms() {
    var link = VendorOffer.create(VENDOR, offer(6500, 25000, false, null), NOW);
    var sameRow =
        VendorOffer.reconstitute(
            link.id(), VENDOR, offer(9000, 30000, false, null), link.createdAt(), NOW, null);
    var other = VendorOffer.create(VENDOR, offer(6500, 25000, false, null), NOW);

    assertThat(sameRow).isEqualTo(link).hasSameHashCodeAs(link);
    assertThat(other).isNotEqualTo(link);
  }

  @Test
  void warnings_shouldFlagAPriceWithoutExchangeThatIsNotHigher() {
    assertThat(offer(6500, 25000, false, null).warnings()).isEmpty();
    assertThat(offer(6500, 6500, false, null).warnings())
        .containsExactly(OfferWarning.PRICE_WITHOUT_EXCHANGE_NOT_HIGHER);
    assertThat(offer(7000, 6500, false, null).warnings())
        .containsExactly(OfferWarning.PRICE_WITHOUT_EXCHANGE_NOT_HIGHER);
  }

  @Test
  void changesTo_shouldListTheChangedFieldNamesInContractOrder() {
    var until = NOW.plusSeconds(60);
    var before = offer(6500, 25000, true, until);
    var after =
        new OfferTerms(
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
    var id = VendorOfferId.generate();
    var offer = offer(6500, 25000, false, null);
    var created = CreatedAt.from(NOW);

    assertThatThrownBy(() -> VendorOffer.reconstitute(null, VENDOR, offer, created, NOW, null))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> VendorOffer.reconstitute(id, null, offer, created, NOW, null))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> VendorOffer.reconstitute(id, VENDOR, null, created, NOW, null))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> VendorOffer.reconstitute(id, VENDOR, offer, null, NOW, null))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThatThrownBy(() -> VendorOffer.reconstitute(id, VENDOR, offer, created, null, null))
        .isInstanceOf(InvalidDomainValueException.class);
    var size = BottleSize.of(BigDecimal.TEN);
    var price = Price.fcfa(1);
    assertThatThrownBy(() -> new OfferTerms(null, size, price, price, false, null))
        .isInstanceOf(InvalidDomainValueException.class);
  }
}
