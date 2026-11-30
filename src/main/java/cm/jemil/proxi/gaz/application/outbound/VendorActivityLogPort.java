/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.outbound;

import cm.jemil.proxi.gaz.domain.vendoractivity.VendorActivityEntry;

/** Append-only log of what vendors do with their own session (ADR 0026). */
public interface VendorActivityLogPort {

  /** Records the entry in the caller's transaction; there must be one. */
  void record(VendorActivityEntry entry);
}
