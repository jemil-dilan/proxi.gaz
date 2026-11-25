/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/** The vendor already sells this brand in this bottle size. */
public class VendorOfferAlreadyExistsException extends DomainException {
  public VendorOfferAlreadyExistsException() {
    super(ErrorCodes.PROXIGAZ_409_004);
  }
}
