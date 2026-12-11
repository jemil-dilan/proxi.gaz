/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.outbound;

import cm.jemil.proxi.gaz.domain.demo.DemoCreatedEvent;
import cm.jemil.proxi.gaz.domain.demo.DemoDeletedEvent;
import cm.jemil.proxi.gaz.domain.demo.DemoUpdatedEvent;
import cm.jemil.proxi.gaz.domain.order.OfferCreatedEvent;

public interface DomainEventPublisher {

  void publishDemoCreatedEvent(DemoCreatedEvent event);

  void publishDemoUpdatedEvent(DemoUpdatedEvent event);

  void publishDemoDeletedEvent(DemoDeletedEvent event);

  void publishOfferCreatedEvent(OfferCreatedEvent event);
}
