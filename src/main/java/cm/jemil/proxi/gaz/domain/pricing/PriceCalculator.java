/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.pricing;

import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.vendor.DeliveryFeeType;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import java.math.BigDecimal;
import java.util.Locale;
import org.jspecify.annotations.Nullable;

/**
 * The single price rule (US-1.3.2, ADR 0005). The quote (PXG-067) and order creation (PXG-022) both
 * use it, so what a client is quoted is what an order computes.
 */
public final class PriceCalculator {

  static final String FIXED = "FIXED";
  static final String NONE = "NONE";

  private PriceCalculator() {}

  /**
   * Price with exchange when the client hands over an empty bottle, otherwise without; plus the
   * vendor's delivery fee, or nothing for pickup. Amounts stay in the offer's currency; a fee in
   * another currency is refused by {@link Money#add}.
   *
   * @throws IllegalStateException for a fee type the contract cannot produce: a misconfigured
   *     vendor must not silently deliver for free
   */
  public static PriceBreakdown quote(
      OfferTerms offer,
      @Nullable DeliveryFeeType feeType,
      @Nullable Money feeAmount,
      boolean hasEmptyBottle,
      boolean isPickup) {
    var price = hasEmptyBottle ? offer.priceWithExchange() : offer.priceWithoutExchange();
    var unitPrice = price.money();
    var none = Money.of(BigDecimal.ZERO, unitPrice.currency());
    var deliveryFee = isPickup ? none : deliveryFee(feeType, feeAmount, none);
    return new PriceBreakdown(unitPrice, deliveryFee, unitPrice.add(deliveryFee));
  }

  private static Money deliveryFee(
      @Nullable DeliveryFeeType feeType, @Nullable Money amount, Money none) {
    if (feeType == null) {
      return none;
    }
    return switch (feeType.value().toUpperCase(Locale.ROOT)) {
      case NONE -> none;
      case FIXED -> amount == null ? none : amount;
      default ->
          throw new IllegalStateException("unsupported delivery fee type: " + feeType.value());
    };
  }
}
