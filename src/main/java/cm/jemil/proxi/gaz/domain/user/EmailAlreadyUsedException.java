/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.user;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/** The email is already the identity of another account. */
public class EmailAlreadyUsedException extends DomainException {

  public EmailAlreadyUsedException() {
    super(ErrorCodes.PROXIGAZ_409_005);
  }
}
