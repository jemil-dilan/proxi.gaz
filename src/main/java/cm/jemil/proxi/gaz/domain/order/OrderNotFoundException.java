/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/**
 * The order does not exist, is not visible to the caller, or the tracking token does not match. All
 * three cases are deliberately indistinguishable so public references cannot be enumerated.
 */
public class OrderNotFoundException extends DomainException {
  public OrderNotFoundException() {
    super(ErrorCodes.PROXIGAZ_404_005);
  }
}
