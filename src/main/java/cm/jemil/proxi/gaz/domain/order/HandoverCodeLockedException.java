/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/**
 * Three wrong handover codes were submitted: the order is locked and needs an admin (D8, Analysis
 * 4.1).
 */
public class HandoverCodeLockedException extends DomainException {
  public HandoverCodeLockedException() {
    super(ErrorCodes.PROXIGAZ_409_015);
  }
}
