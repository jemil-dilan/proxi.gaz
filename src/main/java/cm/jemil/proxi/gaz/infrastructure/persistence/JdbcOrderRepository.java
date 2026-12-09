/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.application.outbound.OrderRepository;
import cm.jemil.proxi.gaz.domain.order.MaxActiveOrdersException;
import cm.jemil.proxi.gaz.domain.order.Order;
import cm.jemil.proxi.gaz.domain.order.OrderEvent;
import cm.jemil.proxi.gaz.domain.order.OrderOffer;
import cm.jemil.proxi.gaz.domain.shared.PhoneNumber;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;

/** JDBC adapter for the order creation aggregate, kept in one caller-managed transaction. */
final class JdbcOrderRepository implements OrderRepository {

  private final NamedParameterJdbcTemplate jdbc;

  JdbcOrderRepository(NamedParameterJdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public int reserveActiveSlot(PhoneNumber clientPhone) {
    jdbc.getJdbcTemplate()
        .execute(
            (ConnectionCallback<Void>)
                connection -> {
                  try (var statement =
                      connection.prepareStatement(
                          "SELECT pg_advisory_xact_lock(hashtextextended(?, 0))")) {
                    statement.setString(1, clientPhone.value());
                    statement.execute();
                  }
                  return null;
                });
    var occupied =
        jdbc.queryForList(
            "SELECT c_active_slot FROM t_orders WHERE c_client_phone = :phone AND c_active_slot IS"
                + " NOT NULL",
            Map.of("phone", clientPhone.value()),
            Integer.class);
    Set<Integer> slots = Set.copyOf(occupied);
    for (int slot = 1; slot <= 2; slot++) {
      if (!slots.contains(slot)) {
        return slot;
      }
    }
    throw new MaxActiveOrdersException();
  }

  @Override
  public void insert(Order order, OrderOffer offer, List<OrderEvent> events) {
    var params =
        new MapSqlParameterSource()
            .addValue("id", order.id().value())
            .addValue("phone", order.clientPhone().value())
            .addValue("vendor", order.requestedVendorId().value())
            .addValue("brandLink", order.requestedVendorOfferId().value())
            .addValue("status", order.status().name())
            .addValue("trackingHash", order.trackingTokenHash().value())
            .addValue("code", order.confirmationCode().value())
            .addValue("hasEmptyBottle", order.hasEmptyBottle())
            .addValue("pickup", order.isPickup())
            .addValue("landmark", order.clientLandmark(), Types.VARCHAR)
            .addValue("unitPrice", order.unitPrice().amount())
            .addValue("deliveryFee", order.deliveryFee().amount())
            .addValue("total", order.quotedTotal().amount())
            .addValue("createdAt", timestamp(order.createdAt()), Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("publicRef", order.publicRef().value())
            .addValue("brand", order.brandId().value())
            .addValue("size", order.size().kg())
            .addValue("activeSlot", order.activeSlot())
            .addValue(
                "latitude",
                order.clientLocation() == null ? null : order.clientLocation().latitude(),
                Types.DOUBLE)
            .addValue(
                "longitude",
                order.clientLocation() == null ? null : order.clientLocation().longitude(),
                Types.DOUBLE);
    jdbc.update(
        """
        INSERT INTO t_orders (
          c_id, c_client_phone, c_requested_vendor_id, c_requested_vendor_brand_id, c_status,
          c_tracking_token_hash, c_confirmation_code, c_code_attempts, c_has_empty_bottle, c_is_pickup,
          c_client_landmark, c_unit_price, c_delivery_fee, c_quoted_total, c_created_at, c_updated_at,
          c_public_ref, c_brand_id, c_size_kg, c_attempt_count, c_active_slot, c_version, c_client_location)
        VALUES (
          :id, :phone, :vendor, :brandLink, :status, :trackingHash, :code, 0, :hasEmptyBottle, :pickup,
          :landmark, :unitPrice, :deliveryFee, :total, :createdAt, :createdAt,
          :publicRef, :brand, :size, 1, :activeSlot, 0,
          CASE WHEN :latitude IS NULL OR :longitude IS NULL THEN NULL
            ELSE ST_SetSRID(ST_MakePoint(:longitude, :latitude), 4326)::geography END)
        """,
        params);

    jdbc.update(
        """
        INSERT INTO t_order_offers (
          c_id, c_order_id, c_vendor_id, c_vendor_brand_id, c_status, c_attempt_no,
          c_expires_at, c_created_at, c_unit_price_snapshot, c_delivery_fee_snapshot, c_total_snapshot)
        VALUES (:id, :orderId, :vendorId, :brandLinkId, :status, :attempt,
          :expiresAt, :createdAt, :unitPrice, :deliveryFee, :total)
        """,
        new MapSqlParameterSource()
            .addValue("id", offer.id().value())
            .addValue("orderId", offer.orderId().value())
            .addValue("vendorId", offer.vendorId().value())
            .addValue("brandLinkId", offer.vendorOfferId().value())
            .addValue("status", offer.status().name())
            .addValue("attempt", offer.attemptNo())
            .addValue("expiresAt", timestamp(offer.expiresAt()), Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("createdAt", timestamp(offer.createdAt()), Types.TIMESTAMP_WITH_TIMEZONE)
            .addValue("unitPrice", offer.priceSnapshot().unitPrice().amount())
            .addValue("deliveryFee", offer.priceSnapshot().deliveryFee().amount())
            .addValue("total", offer.priceSnapshot().total().amount()));

    var eventSql =
        """
        INSERT INTO t_order_events (
          c_id, c_order_id, c_offer_id, c_type, c_from_status, c_to_status,
          c_actor_type, c_actor_id, c_metadata, c_created_at)
        VALUES (:id, :orderId, :offerId, :type, :fromStatus, :toStatus,
          :actorType, :actorId, CAST(:metadata AS jsonb), :createdAt)
        """;
    for (var event : events) {
      var eventParams =
          new MapSqlParameterSource()
              .addValue("id", event.id())
              .addValue("orderId", event.orderId().value())
              .addValue(
                  "offerId", event.offerId() == null ? null : event.offerId().value(), Types.OTHER)
              .addValue("type", event.type().name())
              .addValue("fromStatus", event.fromStatus(), Types.VARCHAR)
              .addValue("toStatus", event.toStatus())
              .addValue("actorType", event.actorType().name())
              .addValue("actorId", event.actorId(), Types.OTHER)
              .addValue("metadata", "{}")
              .addValue("createdAt", timestamp(event.createdAt()), Types.TIMESTAMP_WITH_TIMEZONE);
      jdbc.update(eventSql, eventParams);
    }
  }

  private static OffsetDateTime timestamp(Instant value) {
    return value.atOffset(ZoneOffset.UTC);
  }
}
