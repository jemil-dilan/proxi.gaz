/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import java.util.UUID;

public record OrderId(UUID value) {

  public static OrderId generate() {
    return new OrderId(UUID.randomUUID());
  }

  public static OrderId from(UUID value) {
    return new OrderId(value);
  }
}
