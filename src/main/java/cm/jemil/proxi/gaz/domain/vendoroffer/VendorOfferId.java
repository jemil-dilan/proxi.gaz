/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.util.UUID;

public record VendorOfferId(UUID value) {
  public VendorOfferId {
    if (value == null) {
      throw new InvalidDomainValueException("vendor offer id must not be null");
    }
  }

  public static VendorOfferId generate() {
    return new VendorOfferId(UUID.randomUUID());
  }

  public static VendorOfferId from(UUID value) {
    return new VendorOfferId(value);
  }
}
