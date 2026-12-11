/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import java.util.UUID;

public record OrderOfferId(UUID value) {

  public static OrderOfferId generate() {
    return new OrderOfferId(UUID.randomUUID());
  }

  public static OrderOfferId from(UUID value) {
    return new OrderOfferId(value);
  }
}
