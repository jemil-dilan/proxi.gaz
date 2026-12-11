/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.application.views.VendorOrderSummary;
import cm.jemil.proxi.gaz.domain.shared.PageData;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import lombok.RequiredArgsConstructor;

/** The vendor order dashboard: orders proposed to or confirmed by this vendor, newest first. */
@RequiredArgsConstructor
public class ListVendorOrdersUseCase {

  private final OrderRepository orderRepository;

  public PageData<VendorOrderSummary> execute(Command command) {
    return orderRepository.findVendorOrders(command.vendorId(), command.page(), command.size());
  }

  public record Command(VendorId vendorId, int page, int size) {}
}
