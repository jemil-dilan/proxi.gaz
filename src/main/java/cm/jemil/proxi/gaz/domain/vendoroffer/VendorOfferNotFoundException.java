/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/** The offer does not exist for this vendor, or it was removed. */
public class VendorOfferNotFoundException extends DomainException {
  public VendorOfferNotFoundException() {
    super(ErrorCodes.PROXIGAZ_404_003);
  }
}
