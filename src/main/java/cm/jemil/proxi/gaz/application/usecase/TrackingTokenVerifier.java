/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.application.usecase;

import cm.jemil.proxi.gaz.application.views.OrderLookup;
import cm.jemil.proxi.gaz.domain.order.OrderNotFoundException;
import cm.jemil.proxi.gaz.domain.order.TrackingToken;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

/**
 * Verifies a raw tracking token against the stored hash in constant time. An unknown reference and
 * a wrong token both raise {@link OrderNotFoundException} so public references cannot be
 * enumerated.
 */
final class TrackingTokenVerifier {

  private TrackingTokenVerifier() {}

  static void verify(OrderLookup lookup, String rawToken) {
    var candidate = TrackingToken.from(rawToken).sha256Hash();
    var expected = lookup.order().trackingTokenHash();
    var matches =
        MessageDigest.isEqual(
            candidate.value().getBytes(StandardCharsets.US_ASCII),
            expected.value().getBytes(StandardCharsets.US_ASCII));
    if (!matches) {
      throw new OrderNotFoundException();
    }
  }
}
