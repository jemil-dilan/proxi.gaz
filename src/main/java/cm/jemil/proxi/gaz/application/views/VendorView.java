/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.views;

import cm.jemil.proxi.gaz.infrastructure.persistence.JpaPhoneNumber;
import java.time.Instant;
import java.util.UUID;
import javax.money.MonetaryAmount;
import org.locationtech.jts.geom.Point;

public interface VendorView {

  interface VendorView1 extends VendorView {
    UUID getVendorId();

    UUID getUserId();

    String getName();

    JpaPhoneNumber getPhone();

    Point getLocation();

    String getAddressText();

    boolean getIsStation();

    String getDeliveryFeeType();

    MonetaryAmount getDeliveryFeeAmount();

    boolean getIsActive();

    boolean getIsOpenNow();

    Instant getCreatedAt();

    Instant getUpdatedAt();

    String getEmail();

    boolean getHasActiveSession();

    Instant getSessionCreatedAt();

    Instant getSessionLastUsedAt();
  }
}
