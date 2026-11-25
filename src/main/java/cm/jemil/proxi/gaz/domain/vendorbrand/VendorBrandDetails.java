/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendorbrand;

import cm.jemil.proxi.gaz.domain.brand.BrandName;

/** An offer with the display name of its brand, as admins see it. */
public record VendorBrandDetails(VendorBrand vendorBrand, BrandName brandName) {}
