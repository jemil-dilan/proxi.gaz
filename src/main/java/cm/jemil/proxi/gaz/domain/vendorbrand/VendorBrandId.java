/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.util.UUID;

public record VendorBrandId(UUID value) {
  public VendorBrandId {
    if (value == null) {
      throw new InvalidDomainValueException("vendor brand id must not be null");
    }
  }

  public static VendorBrandId generate() {
    return new VendorBrandId(UUID.randomUUID());
  }

  public static VendorBrandId from(UUID value) {
    return new VendorBrandId(value);
  }
}
