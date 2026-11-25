/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.pricing;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.shared.Currency;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PriceCalculatorTest {

  private static final OfferTerms OFFER =
      new OfferTerms(
          BrandId.generate(),
          BottleSize.of(new BigDecimal("12.5")),
          Price.fcfa(6500),
          Price.fcfa(25000),
          false,
          null);

  /** Exchange x pickup x fee type; an empty type column means "no fee type". */
  @ParameterizedTest(name = "exchange={0} pickup={1} type={2} amount={3} -> {4} + {5} = {6}")
  @CsvSource({
    "true,  false, FIXED, 500,  6500,  500, 7000",
    "false, false, FIXED, 500,  25000, 500, 25500",
    "true,  true,  FIXED, 500,  6500,  0,   6500",
    "false, true,  FIXED, 500,  25000, 0,   25000",
    "true,  false, FIXED, 0,    6500,  0,   6500",
    "true,  false, NONE,  ,     6500,  0,   6500",
    "false, false, NONE,  700,  25000, 0,   25000",
    "true,  false, ,      ,     6500,  0,   6500",
    "true,  false, fixed, 300,  6500,  300, 6800",
    "true,  false, FIXED, ,     6500,  0,   6500"
  })
  void quote_shouldAddTheRightPriceAndFee(
      boolean hasEmptyBottle,
      boolean isPickup,
      String feeType,
      Integer feeAmount,
      int unitPrice,
      int deliveryFee,
      int total) {
    var breakdown =
        PriceCalculator.quote(
            OFFER,
            feeType == null ? null : DeliveryFeeType.from(feeType),
            feeAmount == null ? null : Money.fcfa(feeAmount),
            hasEmptyBottle,
            isPickup);

    assertThat(breakdown)
        .isEqualTo(
            new PriceBreakdown(Money.fcfa(unitPrice), Money.fcfa(deliveryFee), Money.fcfa(total)));
  }

  @Test
  void quote_shouldRefuseAFeeTypeItDoesNotKnowRatherThanDeliverForFree() {
    var unknown = DeliveryFeeType.from("per-km");
    var amount = Money.fcfa(100);

    assertThatThrownBy(() -> PriceCalculator.quote(OFFER, unknown, amount, true, false))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("per-km");
  }

  @Test
  void quote_shouldIgnoreEvenAnUnknownFeeTypeForPickup() {
    var breakdown =
        PriceCalculator.quote(OFFER, DeliveryFeeType.from("per-km"), Money.fcfa(100), true, true);

    assertThat(breakdown.deliveryFee()).isEqualTo(Money.fcfa(0));
  }

  @Test
  void quote_shouldKeepTheOfferCurrencyForAFreeDelivery() {
    var euros =
        new OfferTerms(
            BrandId.generate(),
            BottleSize.of(new BigDecimal("12.5")),
            Price.of(new BigDecimal("9.50"), Currency.EUR),
            Price.of(new BigDecimal("38"), Currency.EUR),
            false,
            null);

    var breakdown = PriceCalculator.quote(euros, null, null, true, true);

    assertThat(breakdown.deliveryFee()).isEqualTo(Money.of(BigDecimal.ZERO, Currency.EUR));
    assertThat(breakdown.total()).isEqualTo(Money.of(new BigDecimal("9.50"), Currency.EUR));
  }

  @Test
  void quote_shouldRefuseAFeeInAnotherCurrencyThanTheOffer() {
    var fixed = DeliveryFeeType.from("FIXED");
    var euroFee = Money.of(BigDecimal.ONE, Currency.EUR);

    assertThatThrownBy(() -> PriceCalculator.quote(OFFER, fixed, euroFee, true, false))
        .isInstanceOf(InvalidDomainValueException.class);
  }
}
