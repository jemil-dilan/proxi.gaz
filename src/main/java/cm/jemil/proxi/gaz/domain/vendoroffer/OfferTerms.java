/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * What a vendor sells: a catalogue brand in one bottle size, its two prices and its availability.
 * Both prices must share one currency. {@code availableUntil} is only meaningful while the offer is
 * available, so it is dropped otherwise.
 */
public record OfferTerms(
    BrandId brandId,
    BottleSize size,
    Price priceWithExchange,
    Price priceWithoutExchange,
    boolean available,
    @Nullable Instant availableUntil) {

  public OfferTerms {
    if (brandId == null
        || size == null
        || priceWithExchange == null
        || priceWithoutExchange == null) {
      throw new InvalidDomainValueException("offer terms fields must not be null");
    }
    if (priceWithExchange.currency() != priceWithoutExchange.currency()) {
      throw new InvalidDomainValueException("both offer prices must use the same currency");
    }
    if (!available) {
      availableUntil = null;
    }
  }

  /**
   * An offer switched on must say until when, and that instant must still be ahead: an offer that
   * is already expired when written would be invisible straight away.
   */
  void requireSellableAt(Instant now) {
    if (available && (availableUntil == null || !availableUntil.isAfter(now))) {
      throw new InvalidDomainValueException(
          "availableUntil must be in the future when the offer is available");
    }
  }

  /** The same offer with another availability; brand, size and prices are kept. */
  public VendorBrandOffer withAvailability(boolean isAvailable, @Nullable Instant until) {
    return new VendorBrandOffer(
        brandId, size, priceWithExchange, priceWithoutExchange, isAvailable, until);
  }

  public List<OfferWarning> warnings() {
    return warningsFor(priceWithExchange, priceWithoutExchange);
  }

  /** Non-blocking remarks for a pair of prices; the offer is still valid with them. */
  public static List<OfferWarning> warningsFor(Price withExchange, Price withoutExchange) {
    return withoutExchange.isAbove(withExchange)
        ? List.of()
        : List.of(OfferWarning.PRICE_WITHOUT_EXCHANGE_NOT_HIGHER);
  }

  /** The same terms switched off; used by the soft delete. */
  public OfferTerms deactivated() {
    return new OfferTerms(brandId, size, priceWithExchange, priceWithoutExchange, false, null);
  }

  /** Names (contract spelling) of the fields that differ in {@code other}; never their values. */
  public List<String> changesTo(OfferTerms other) {
    var changed = new ArrayList<String>();
    if (!brandId.equals(other.brandId)) {
      changed.add("brandId");
    }
    if (!size.equals(other.size)) {
      changed.add("sizeKg");
    }
    if (!priceWithExchange.equals(other.priceWithExchange)) {
      changed.add("priceWithExchange");
    }
    if (!priceWithoutExchange.equals(other.priceWithoutExchange)) {
      changed.add("priceWithoutExchange");
    }
    if (available != other.available) {
      changed.add("isAvailable");
    }
    if (!Objects.equals(availableUntil, other.availableUntil)) {
      changed.add("availableUntil");
    }
    return List.copyOf(changed);
  }
}
