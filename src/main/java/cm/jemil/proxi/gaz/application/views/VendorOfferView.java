/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;
import javax.money.MonetaryAmount;

public interface VendorOfferView {

  interface VendorOfferView1 extends VendorOfferView {
    UUID getId();

    UUID getVendorId();

    UUID getBrandId();

    String getBrandName();

    BigDecimal getSize();

    MonetaryAmount getPriceWithExchange();

    MonetaryAmount getPriceWithoutExchange();

    boolean getAvailable();

    Instant getAvailableUntil();

    Instant getCreatedAt();

    Instant getUpdatedAt();

    Instant getDeletedAt();
  }
}
