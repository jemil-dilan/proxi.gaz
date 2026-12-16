/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/** The submitted handover code is wrong; some attempts remain before the lock (Analysis 4.1). */
public class WrongHandoverCodeException extends DomainException {

  private final int attemptsLeft;

  public WrongHandoverCodeException(int attemptsLeft) {
    super(ErrorCodes.PROXIGAZ_409_016);
    this.attemptsLeft = attemptsLeft;
  }

  public int attemptsLeft() {
    return attemptsLeft;
  }
}
