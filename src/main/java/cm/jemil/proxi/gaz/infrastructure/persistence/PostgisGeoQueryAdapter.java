/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import cm.jemil.proxi.gaz.application.outbound.GeoQueryPort;
import cm.jemil.proxi.gaz.application.views.NearbySearch;
import cm.jemil.proxi.gaz.application.views.NearbyVendor;
import cm.jemil.proxi.gaz.domain.shared.Money;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import cm.jemil.proxi.gaz.domain.vendoroffer.Price;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.jspecify.annotations.Nullable;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.transaction.annotation.Transactional;

/**
 * PostGIS nearby search (PXG-020) in two steps: the nearest vendors with at least one matching
 * offer sellable now, then those vendors' matching sellable offers. Both embed {@link
 * AvailabilitySql} with the caller's {@code now}.
 *
 * <p>{@code ST_MakePoint} takes <b>longitude first</b>; {@code geography} makes {@code ST_DWithin}
 * and {@code ST_Distance} work in metres and lets {@code idx_vendors_location} (GIST) serve the
 * radius filter.
 */
@RequiredArgsConstructor
class PostgisGeoQueryAdapter implements GeoQueryPort {

  private static final String CENTRE = "ST_SetSRID(ST_MakePoint(:lng, :lat), 4326)::geography";

  private static final String MATCHING_OFFER =
      AvailabilitySql.CURRENTLY_AVAILABLE
          + " AND (CAST(:brandId AS uuid) IS NULL OR vb.c_brand_id = CAST(:brandId AS uuid))"
          + " AND (CAST(:sizeKg AS numeric) IS NULL OR vb.c_size_kg = CAST(:sizeKg AS numeric))";

  /** Package-private for the index test, which plans exactly this statement. */
  static final String VENDOR_STEP =
      "SELECT v.c_id, v.c_name, v.c_address_text, v.c_is_station, v.c_delivery_fee_type,"
          + " v.c_delivery_fee_amount, ST_Y(v.c_location::geometry) AS latitude,"
          + " ST_X(v.c_location::geometry) AS longitude, ST_Distance(v.c_location, "
          + CENTRE
          + ") AS distance"
          + " FROM t_vendors v"
          + " WHERE ST_DWithin(v.c_location, "
          + CENTRE
          + ", :radius)"
          + " AND EXISTS (SELECT 1 FROM t_vendor_brands vb WHERE vb.c_vendor_id = v.c_id AND "
          + MATCHING_OFFER
          + ")"
          + " ORDER BY distance, v.c_id"
          + " LIMIT :limit";

  private static final String OFFER_STEP =
      "SELECT vb.c_vendor_id, vb.c_id, vb.c_brand_id, b.c_name, vb.c_size_kg,"
          + " vb.c_price_with_exchange, vb.c_price_without_exchange"
          + " FROM t_vendor_brands vb"
          + " JOIN t_vendors v ON v.c_id = vb.c_vendor_id"
          + " JOIN t_brands b ON b.c_id = vb.c_brand_id"
          + " WHERE vb.c_vendor_id IN (:vendorIds) AND "
          + MATCHING_OFFER
          + " ORDER BY LOWER(b.c_name), b.c_name, vb.c_size_kg";

  private final NamedParameterJdbcTemplate jdbc;

  @Override
  @Transactional(readOnly = true)
  public List<NearbyVendor> findNearby(NearbySearch search, Instant now) {
    var parameters = parameters(search, now);
    var vendors = jdbc.query(VENDOR_STEP, parameters, PostgisGeoQueryAdapter::vendorRow);
    if (vendors.isEmpty()) {
      return List.of();
    }
    var offers = new LinkedHashMap<UUID, List<NearbyVendor.Offer>>();
    vendors.forEach(vendor -> offers.put(vendor.id(), new ArrayList<>()));
    parameters.addValue("vendorIds", List.copyOf(offers.keySet()));
    jdbc.query(
        OFFER_STEP,
        parameters,
        (ResultSet rs) -> {
          offers
              .get(rs.getObject("c_vendor_id", UUID.class))
              .add(
                  new NearbyVendor.Offer(
                      rs.getObject("c_id", UUID.class),
                      rs.getObject("c_brand_id", UUID.class),
                      rs.getString("c_name"),
                      rs.getBigDecimal("c_size_kg"),
                      new Price(StoredMoney.read(rs.getString("c_price_with_exchange"))),
                      new Price(StoredMoney.read(rs.getString("c_price_without_exchange")))));
        });
    return vendors.stream().map(vendor -> vendor.toNearby(offers.get(vendor.id()))).toList();
  }

  /** Typed so that Postgres can tell the type of a null filter. */
  static MapSqlParameterSource parameters(NearbySearch search, Instant now) {
    var brandId = search.brandId();
    var size = search.size();
    return new MapSqlParameterSource()
        .addValue("lng", search.centre().longitude())
        .addValue("lat", search.centre().latitude())
        .addValue("radius", search.radiusMeters())
        .addValue("limit", search.limit())
        .addValue(
            AvailabilitySql.NOW_PARAMETER,
            now.atOffset(ZoneOffset.UTC),
            Types.TIMESTAMP_WITH_TIMEZONE)
        .addValue("brandId", brandId == null ? null : brandId.value(), Types.OTHER)
        .addValue("sizeKg", size == null ? null : size.kg(), Types.NUMERIC);
  }

  private static VendorRow vendorRow(ResultSet rs, int rowNumber) throws SQLException {
    return new VendorRow(
        rs.getObject("c_id", UUID.class),
        rs.getString("c_name"),
        rs.getString("c_address_text"),
        rs.getBoolean("c_is_station"),
        rs.getString("c_delivery_fee_type"),
        StoredMoney.read(rs.getString("c_delivery_fee_amount")),
        rs.getDouble("latitude"),
        rs.getDouble("longitude"),
        rs.getDouble("distance"));
  }

  private record VendorRow(
      UUID id,
      String name,
      String addressText,
      boolean isStation,
      String deliveryFeeType,
      @Nullable Money deliveryFeeAmount,
      double latitude,
      double longitude,
      double distance) {

    NearbyVendor toNearby(List<NearbyVendor.Offer> offers) {
      return new NearbyVendor(
          VendorId.from(id),
          name,
          addressText,
          isStation,
          deliveryFeeType,
          deliveryFeeAmount,
          distance,
          latitude,
          longitude,
          offers);
    }
  }
}
