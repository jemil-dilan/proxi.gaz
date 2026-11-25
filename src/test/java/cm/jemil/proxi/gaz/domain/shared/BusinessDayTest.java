/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BusinessDayTest {

  /** Douala is UTC+1 all year (no daylight saving): local midnight is 23:00 UTC. */
  @ParameterizedTest
  @CsvSource({
    "2026-11-25T08:00:00Z, 2026-11-25T23:00:00Z",
    "2026-11-25T22:59:59Z, 2026-11-25T23:00:00Z",
    "2026-11-25T23:00:00Z, 2026-11-26T23:00:00Z",
    "2026-11-25T23:30:00Z, 2026-11-26T23:00:00Z",
    "2026-06-30T23:00:00Z, 2026-07-01T23:00:00Z",
    "2026-12-31T22:00:00Z, 2026-12-31T23:00:00Z"
  })
  void endOfDay_shouldBeTheNextLocalMidnightInDouala(Instant now, Instant expected) {
    assertThat(BusinessDay.endOfDay(now)).isEqualTo(expected).isAfter(now);
  }
}
