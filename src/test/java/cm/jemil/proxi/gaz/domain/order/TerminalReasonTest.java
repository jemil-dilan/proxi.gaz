/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.order;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class TerminalReasonTest {

  @Test
  void values_matchOrderTerminalReasonsFromSpecification() {
    assertThat(Set.of(TerminalReason.values()))
        .containsExactlyInAnyOrder(
            TerminalReason.ATTEMPTS_EXHAUSTED,
            TerminalReason.NO_ELIGIBLE_VENDOR,
            TerminalReason.PICKUP_NO_FALLBACK,
            TerminalReason.CLIENT_CANCELLED,
            TerminalReason.ADMIN_CANCELLED,
            TerminalReason.VENDOR_WITHDREW,
            TerminalReason.DELIVERY_TIMEOUT);

    assertThat(Set.of(TerminalReason.values()).stream().map(Enum::name).collect(Collectors.toSet()))
        .hasSize(7);
  }
}
