/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

/**
 * SQL twin of {@link cm.jemil.proxi.gaz.domain.vendoroffer.Availability}: the same "sellable now"
 * rule as a {@code WHERE} fragment for native queries (nearby search, PXG-020). {@code
 * AvailabilitySqlDataTest} checks that both select the same offers; change them together.
 *
 * <p>The query must alias {@code t_vendors} as {@code v} and {@code t_vendor_brands} as {@code vb},
 * and bind {@link #NOW_PARAMETER} to the application clock: never the database's {@code now()}, so
 * tests control time and every caller agrees on the instant.
 */
final class AvailabilitySql {

  static final String NOW_PARAMETER = "now";

  static final String CURRENTLY_AVAILABLE =
      "(v.c_is_active AND v.c_is_open_now AND vb.c_is_available"
          + " AND vb.c_available_until > :now AND vb.c_deleted_at IS NULL)";

  private AvailabilitySql() {}
}
