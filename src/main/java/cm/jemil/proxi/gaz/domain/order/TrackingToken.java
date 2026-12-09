/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

/** Opaque public tracking token (never the sequential order id). */
public record TrackingToken(String value) {

  private static final SecureRandom SECURE_RANDOM = new SecureRandom();

  public TrackingToken {
    if (value == null || value.isBlank()) {
      throw new InvalidDomainValueException("tracking token must not be blank");
    }
    value = value.trim();
  }

  public static TrackingToken generate() {
    byte[] secret = new byte[32];
    SECURE_RANDOM.nextBytes(secret);
    return new TrackingToken(Base64.getUrlEncoder().withoutPadding().encodeToString(secret));
  }

  public static TrackingToken from(String value) {
    return new TrackingToken(value);
  }

  public TrackingTokenHash sha256Hash() {
    try {
      var hash =
          MessageDigest.getInstance("SHA-256").digest(value.getBytes(StandardCharsets.UTF_8));
      return TrackingTokenHash.from(HexFormat.of().formatHex(hash));
    } catch (NoSuchAlgorithmException exception) {
      throw new IllegalStateException("SHA-256 is required by the Java platform", exception);
    }
  }
}
