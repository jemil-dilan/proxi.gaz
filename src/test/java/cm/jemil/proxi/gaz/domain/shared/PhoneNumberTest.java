/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.shared;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class PhoneNumberTest {

  @ParameterizedTest
  @ValueSource(
      strings = {"+237699002001", "237 699 002 001", "00237699002001", "699002001", "0699002001"})
  void fromClientInput_normalizesSupportedCameroonFormats(String input) {
    assertThat(PhoneNumber.fromClientInput(input).value()).isEqualTo("+237699002001");
  }

  @ParameterizedTest
  @ValueSource(strings = {"", "69900200", "899002001", "+234699002001", "abc"})
  void fromClientInput_rejectsUnsupportedNumbers(String input) {
    assertThatThrownBy(() -> PhoneNumber.fromClientInput(input))
        .isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void from_shouldTrimSurroundingWhitespace() {
    assertThat(PhoneNumber.from(" +237699002001 ").value()).isEqualTo("+237699002001");
  }

  @Test
  void from_shouldRejectBlankValue() {
    assertThatThrownBy(() -> PhoneNumber.from(" ")).isInstanceOf(InvalidDomainValueException.class);
  }

  @Test
  void from_shouldRejectValueLongerThanStorageLimit() {
    String repeat = "1".repeat(33);
    assertThatThrownBy(() -> PhoneNumber.from(repeat))
        .isInstanceOf(InvalidDomainValueException.class);
  }
}
