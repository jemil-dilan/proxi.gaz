/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.audit;

/** Kind of resource an audit entry refers to. Stored by name: never rename a constant. */
public enum AuditTargetType {
  VENDOR,
  BRAND,
  VENDOR_BRAND
}
