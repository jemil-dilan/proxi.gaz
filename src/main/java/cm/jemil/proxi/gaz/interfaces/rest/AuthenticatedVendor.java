/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.interfaces.rest;

import cm.jemil.proxi.gaz.config.VendorPrincipal;
import cm.jemil.proxi.gaz.domain.vendor.InvalidVendorSessionException;
import cm.jemil.proxi.gaz.domain.vendor.VendorId;
import java.util.UUID;
import org.springframework.security.core.context.SecurityContextHolder;

/** The vendor of the current request, from its session; never from the path or the body. */
final class AuthenticatedVendor {

  private AuthenticatedVendor() {}

  static VendorId currentVendorId() {
    var authentication = SecurityContextHolder.getContext().getAuthentication();
    if (authentication != null
        && authentication.getPrincipal() instanceof VendorPrincipal(UUID id)) {
      return VendorId.from(id);
    }
    throw new InvalidVendorSessionException();
  }
}
