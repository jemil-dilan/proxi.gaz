/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.domain.brand.Brand;
import cm.jemil.proxi.gaz.domain.brand.BrandId;
import cm.jemil.proxi.gaz.domain.brand.BrandName;
import cm.jemil.proxi.gaz.domain.shared.CreatedAt;
import cm.jemil.proxi.gaz.domain.vendoroffer.BottleSize;
import cm.jemil.proxi.gaz.domain.vendoroffer.OfferTerms;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import java.math.BigDecimal;
import java.time.Instant;

/** Shared values for the vendor offer use case tests. */
final class VendorOfferFixtures {

  static final Instant NOW = Instant.parse("2026-11-25T10:00:00Z");

  private VendorOfferFixtures() {}

  static Brand brand(String name, boolean active) {
    return new Brand(
        BrandId.generate(), BrandName.from(name), active, CreatedAt.from(NOW.minusSeconds(3600)));
  }

  static OfferTerms offer(BrandId brandId, String sizeKg, int withExchange, int without) {
    return new OfferTerms(
        brandId,
        BottleSize.of(new BigDecimal(sizeKg)),
        Price.fcfa(withExchange),
        Price.fcfa(without),
        true,
        NOW.plusSeconds(3600));
  }
}
