/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

/** Offer lifecycle states and transitions from Analysis §4.2. */
public enum OfferStatus {
  PROPOSED,
  ACCEPTED,
  REFUSED,
  EXPIRED,
  CANCELLED;

  private static final Map<OfferStatus, Set<OfferStatus>> ALLOWED =
      Map.of(
          PROPOSED,
          EnumSet.of(ACCEPTED, REFUSED, EXPIRED, CANCELLED),
          ACCEPTED,
          EnumSet.noneOf(OfferStatus.class),
          REFUSED,
          EnumSet.noneOf(OfferStatus.class),
          EXPIRED,
          EnumSet.noneOf(OfferStatus.class),
          CANCELLED,
          EnumSet.noneOf(OfferStatus.class));

  public boolean canTransitionTo(OfferStatus target) {
    return ALLOWED.getOrDefault(this, Set.of()).contains(target);
  }

  public OfferStatus transitionTo(OfferStatus target) {
    if (!canTransitionTo(target)) {
      throw new InvalidOfferStatusTransitionException(this, target);
    }
    return target;
  }
}
