/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.vendoroffer;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * The availability truth table shared by the domain test and the SQL twin data test: every
 * combination of the three flags with each position of {@code availableUntil} around {@code now}.
 */
public final class AvailabilityCases {

  /** Whole seconds: Postgres keeps microseconds, so "equal" must survive the round trip. */
  public static final Instant NOW = Instant.parse("2026-11-25T12:00:00Z");

  /** Position of {@code availableUntil} relative to {@code now}. */
  public enum Until {
    NONE(null),
    BEFORE(NOW.minus(Duration.ofMinutes(1))),
    EQUAL(NOW),
    AFTER(NOW.plus(Duration.ofMinutes(1)));

    private final Instant value;

    Until(Instant value) {
      this.value = value;
    }

    public Instant value() {
      return value;
    }
  }

  public record Case(
      boolean vendorActive, boolean vendorOpenNow, boolean offerAvailable, Until until) {

    /** Written out on purpose: sellable only when every flag is on and the end is still ahead. */
    public boolean expected() {
      return vendorActive && vendorOpenNow && offerAvailable && until == Until.AFTER;
    }

    @Override
    public String toString() {
      return "active=%s open=%s available=%s until=%s -> %s"
          .formatted(vendorActive, vendorOpenNow, offerAvailable, until, expected());
    }
  }

  private AvailabilityCases() {}

  /** 2 x 2 x 2 flags x 4 positions = 32 cases, exactly one of them sellable. */
  public static List<Case> all() {
    var cases = new ArrayList<Case>();
    for (var active : new boolean[] {false, true}) {
      for (var open : new boolean[] {false, true}) {
        for (var available : new boolean[] {false, true}) {
          for (var until : Until.values()) {
            cases.add(new Case(active, open, available, until));
          }
        }
      }
    }
    return List.copyOf(cases);
  }
}
