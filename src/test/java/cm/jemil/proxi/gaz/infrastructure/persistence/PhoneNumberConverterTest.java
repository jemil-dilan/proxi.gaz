/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;

class PhoneNumberConverterTest {

  private final PhoneNumberConverter converter = new PhoneNumberConverter();

  @Test
  void roundTrip_shouldKeepBothParts() {
    var stored = converter.convertToDatabaseColumn(new JpaPhoneNumber("237", "699001001"));

    assertThat(stored).isEqualTo("237;699001001");
    assertThat(converter.convertToEntityAttribute(stored))
        .isEqualTo(new JpaPhoneNumber("237", "699001001"));
    assertThat(converter.convertToDatabaseColumn(null)).isNull();
    assertThat(converter.convertToEntityAttribute(null)).isNull();
  }

  @Test
  void convertToEntityAttribute_shouldFailOnALegacyOrCorruptValue() {
    assertThatThrownBy(() -> converter.convertToEntityAttribute("+237699001001"))
        .isInstanceOf(IllegalStateException.class);
    assertThatThrownBy(() -> converter.convertToEntityAttribute("237;699;001"))
        .isInstanceOf(IllegalStateException.class);
  }
}
