/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.DomainException;
import cm.jemil.proxi.gaz.domain.ErrorCodes;

/**
 * The order changed concurrently while a lifecycle write held an expected version: the write was
 * not applied. Retrying with a fresh read is safe.
 */
public class OrderConcurrentModificationException extends DomainException {

  public OrderConcurrentModificationException() {
    super(ErrorCodes.PROXIGAZ_409_014, "order changed concurrently; retry with a fresh read");
  }
}
