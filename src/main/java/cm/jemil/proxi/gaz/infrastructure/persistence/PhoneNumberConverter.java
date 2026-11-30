/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import org.apache.commons.lang3.StringUtils;
import org.jspecify.annotations.NullUnmarked;

/**
 * Stores a {@link JpaPhoneNumber} as {@code "countryCode;number"}, e.g. {@code "237;699001001"}.
 * The format is guarded by a check constraint (v-10 changelog); a value that does not match is
 * corrupt data and fails loudly instead of loading as a vendor without a phone. Domain rules are
 * applied by {@link JpaMapper}, not here.
 */
@NullUnmarked
@Converter(autoApply = true)
public class PhoneNumberConverter implements AttributeConverter<JpaPhoneNumber, String> {

  static final String SEPARATOR = ";";

  @Override
  public String convertToDatabaseColumn(JpaPhoneNumber attribute) {
    return attribute == null ? null : attribute.countryCode() + SEPARATOR + attribute.number();
  }

  @Override
  public JpaPhoneNumber convertToEntityAttribute(String dbData) {
    if (StringUtils.isEmpty(dbData)) {
      return null;
    }
    var parts = dbData.split(SEPARATOR, -1);
    if (parts.length != 2) {
      throw new IllegalStateException(
          "stored phone is not 'countryCode;number': '%s'".formatted(dbData));
    }
    return new JpaPhoneNumber(parts[0], parts[1]);
  }
}
