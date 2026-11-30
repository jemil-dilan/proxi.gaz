/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.math.BigDecimal;
import java.time.Instant;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class VendorOfferAvailabilityTest {

  private static final Instant CREATED = Instant.parse("2026-11-25T07:00:00Z");
  private static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");

  private VendorOffer offer;
  private OfferTerms before;

  @BeforeEach
  void setUp() {
    offer =
        VendorOffer.create(
            VendorId.generate(),
            new OfferTerms(
                BrandId.generate(),
                BottleSize.of(new BigDecimal("12.5")),
                Price.fcfa(6500),
                Price.fcfa(25000),
                false,
                null),
            CREATED);
    before = offer.terms();
  }

  @Test
  void switchAvailability_shouldKeepBrandSizeAndPricesAndStampTheUpdate() {
    var until = NOW.plusSeconds(7200);
    var id = offer.id();

    offer.switchAvailability(true, until, NOW);

    var terms = offer.terms();
    assertThat(terms.available()).isTrue();
    assertThat(terms.availableUntil()).isEqualTo(until);
    assertThat(terms.brandId()).isEqualTo(before.brandId());
    assertThat(terms.size()).isEqualTo(before.size());
    assertThat(terms.priceWithExchange()).isEqualTo(before.priceWithExchange());
    assertThat(terms.priceWithoutExchange()).isEqualTo(before.priceWithoutExchange());
    assertThat(offer.id()).isEqualTo(id);
    assertThat(offer.createdAt().value()).isEqualTo(CREATED);
    assertThat(offer.updatedAt()).isEqualTo(NOW);
  }

  @Test
  void switchAvailability_shouldDefaultToTheEndOfTheDayInDoualaWhenSwitchedOnWithoutAnEnd() {
    offer.switchAvailability(true, null, NOW);

    assertThat(offer.terms().availableUntil()).isEqualTo(Instant.parse("2026-11-25T23:00:00Z"));
  }

  @Test
  void switchAvailability_shouldRejectAnEndThatIsNotInTheFutureAndChangeNothing() {
    assertThatThrownBy(() -> offer.switchAvailability(true, NOW, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
    assertThat(offer.terms()).isEqualTo(before);
    assertThat(offer.updatedAt()).isEqualTo(CREATED);
  }

  @Test
  void switchAvailability_shouldDropTheEndWhenSwitchedOff() {
    offer.switchAvailability(true, null, NOW);

    offer.switchAvailability(false, NOW.plusSeconds(60), NOW);

    assertThat(offer.terms().available()).isFalse();
    assertThat(offer.terms().availableUntil()).isNull();
  }

  @Test
  void switchAvailability_shouldRefuseARemovedOffer() {
    offer.remove(NOW);

    assertThatThrownBy(() -> offer.switchAvailability(true, null, NOW))
        .isInstanceOf(InvalidDomainValueException.class);
  }
}
