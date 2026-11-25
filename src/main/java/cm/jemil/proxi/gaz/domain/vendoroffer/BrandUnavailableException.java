/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/**
 * The offer exists but cannot be sold right now (vendor inactive or closed, offer switched off or
 * expired; see {@link Availability}). The client can pick another vendor.
 */
public class BrandUnavailableException extends DomainException {
  public BrandUnavailableException() {
    super(ErrorCodes.PROXIGAZ_409_013);
  }
}
