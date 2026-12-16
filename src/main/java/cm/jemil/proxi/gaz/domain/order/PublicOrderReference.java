/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.security.SecureRandom;

/** Human-shareable reference that does not reveal the internal order identifier. */
public record PublicOrderReference(String value) {

  private static final char[] CROCKFORD = "0123456789ABCDEFGHJKMNPQRSTVWXYZ".toCharArray();
  private static final SecureRandom SECURE_RANDOM = new SecureRandom();

  public PublicOrderReference {
    if (value == null || !value.matches("[0-9A-HJKMNP-TV-Z]{6,8}")) {
      throw new InvalidDomainValueException(
          "public order reference must be 6 to 8 Crockford characters");
    }
  }

  public static PublicOrderReference generate() {
    var reference = new StringBuilder(8);
    for (int index = 0; index < 8; index++) {
      reference.append(CROCKFORD[SECURE_RANDOM.nextInt(CROCKFORD.length)]);
    }
    return new PublicOrderReference(reference.toString());
  }
}
