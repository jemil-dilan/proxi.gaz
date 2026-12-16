/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.jspecify.annotations.Nullable;

/** Immutable audit event stored with an order transition. */
public record OrderEvent(
    UUID id,
    OrderId orderId,
    @Nullable OrderOfferId offerId,
    Type type,
    @Nullable String fromStatus,
    String toStatus,
    ActorType actorType,
    @Nullable UUID actorId,
    Map<String, Object> metadata,
    Instant createdAt) {

  public enum Type {
    ORDER_CREATED,
    OFFER_CREATED,
    VENDOR_ACCEPTED,
    VENDOR_REFUSED,
    OFFER_EXPIRED,
    ORDER_EXPIRED,
    DELIVERY_STARTED,
    HANDOVER_CONFIRMED,
    CODE_REJECTED,
    CLIENT_CANCELLED,
    CLIENT_CONFIRMED_RECEPTION
  }

  public enum ActorType {
    CLIENT,
    VENDOR,
    ADMIN,
    SYSTEM
  }

  public OrderEvent {
    if (id == null
        || orderId == null
        || type == null
        || toStatus == null
        || actorType == null
        || metadata == null
        || createdAt == null) {
      throw new InvalidDomainValueException("order event fields must not be null");
    }
    metadata = Map.copyOf(metadata);
  }
}
