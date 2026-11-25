/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.user;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

public class UserNotFoundException extends DomainException {
  public UserNotFoundException() {
    super(ErrorCodes.PROXIGAZ_404_004);
  }
}
