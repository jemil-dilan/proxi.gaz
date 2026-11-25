/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/** The vendor already sells this brand in this bottle size. */
public class VendorBrandAlreadyExistsException extends DomainException {
  public VendorBrandAlreadyExistsException() {
    super(ErrorCodes.PROXIGAZ_409_004);
  }
}
