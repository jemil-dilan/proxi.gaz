/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import org.jspecify.annotations.Nullable;

/**
 * What a vendor sells: a catalogue brand in one bottle size, its two prices and its availability.
 * {@code availableUntil} is only meaningful while the offer is available, so it is dropped
 * otherwise.
 */
public record VendorBrandOffer(
    BrandId brandId,
    BottleSize size,
    Price priceWithExchange,
    Price priceWithoutExchange,
    boolean available,
    @Nullable Instant availableUntil) {

  public VendorBrandOffer {
    if (brandId == null
        || size == null
        || priceWithExchange == null
        || priceWithoutExchange == null) {
      throw new InvalidDomainValueException("vendor brand offer fields must not be null");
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

  public List<VendorBrandWarning> warnings() {
    return priceWithoutExchange.isAbove(priceWithExchange)
        ? List.of()
        : List.of(VendorBrandWarning.PRICE_WITHOUT_EXCHANGE_NOT_HIGHER);
  }

  /** Names (contract spelling) of the fields that differ in {@code other}; never their values. */
  public List<String> changesTo(VendorBrandOffer other) {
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
