/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.outbound;

import cm.jemil.proxi.gaz.domain.order.Order;
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderOffer;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import java.util.List;

/** Persistence port for order creation and per-phone active-slot allocation. */
public interface OrderRepository {

  /** Reserves an available active slot while the caller's transaction holds the phone lock. */
  int reserveActiveSlot(PhoneNumber clientPhone);

  /**
   * Inserts the order, its initial offer, and its creation audit events in the caller's
   * transaction.
   */
  void insert(Order order, OrderOffer offer, List<OrderEvent> events);
}
