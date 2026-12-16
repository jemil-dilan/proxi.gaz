/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

public class MaxActiveOrdersException extends DomainException {

  public MaxActiveOrdersException() {
    super(ErrorCodes.PROXIGAZ_409_010, "client already has two active orders");
  }
}
