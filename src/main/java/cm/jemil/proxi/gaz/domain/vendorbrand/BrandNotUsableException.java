/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/** The brand is not in the catalogue or is inactive, so it cannot be offered. */
public class BrandNotUsableException extends DomainException {
  public BrandNotUsableException() {
    super(ErrorCodes.PROXIGAZ_422_001);
  }
}
