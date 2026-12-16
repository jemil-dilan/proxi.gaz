/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.domain.shared;

import cm.jemil.proxi.gaz.domain.InvalidDomainValueException;
import java.util.List;
import java.util.regex.Pattern;

/**
 * A phone number kept as its international dialling code and national number, so the API can send
 * both parts back and forth. {@link #value()} composes the E.164 form stored in the database.
 *
 * <p>The supported dialling codes are the countries the platform serves, enforced on every instance
 * so that what is saved can always be read back. Adding a country is one entry in {@link
 * #SUPPORTED_DIALLING_CODES}.
 */
public record PhoneNumber(String countryCode, String nationalNumber) {

  private static final Pattern COUNTRY_CODE = Pattern.compile("^\\d{1,3}$");
  private static final Pattern NATIONAL_NUMBER = Pattern.compile("^\\d{4,14}$");
  private static final int MAX_E164_DIGITS = 15;
  private static final List<String> SUPPORTED_DIALLING_CODES = List.of("237");

  public PhoneNumber {
    if (countryCode == null || !COUNTRY_CODE.matcher(countryCode).matches()) {
      throw new InvalidDomainValueException("phone country code must be 1 to 3 digits");
    }
    if (nationalNumber == null || !NATIONAL_NUMBER.matcher(nationalNumber).matches()) {
      throw new InvalidDomainValueException("phone national number must be 4 to 14 digits");
    }
    if (!SUPPORTED_DIALLING_CODES.contains(countryCode)) {
      throw new InvalidDomainValueException("phone country code is not supported: " + countryCode);
    }
    if (countryCode.length() + nationalNumber.length() > MAX_E164_DIGITS) {
      throw new InvalidDomainValueException("phone number is longer than E.164 allows");
    }
  }

  public static PhoneNumber of(String countryCode, String nationalNumber) {
    return new PhoneNumber(countryCode, nationalNumber);
  }

  /** Parses an E.164 value such as {@code +237699002001}. */
  public static PhoneNumber from(String value) {
    if (value == null) {
      throw new InvalidDomainValueException("phone must be non-blank and at most 32 characters");
    }
    var trimmed = value.trim();
    if (trimmed.isEmpty() || trimmed.length() > 32) {
      throw new InvalidDomainValueException("phone must be non-blank and at most 32 characters");
    }
    var digits = trimmed.startsWith("+") ? trimmed.substring(1) : trimmed;
    if (digits.length() > MAX_E164_DIGITS || !digits.chars().allMatch(Character::isDigit)) {
      throw new InvalidDomainValueException("phone must be an E.164 number");
    }
    return SUPPORTED_DIALLING_CODES.stream()
        .filter(code -> digits.startsWith(code) && digits.length() > code.length())
        .findFirst()
        .map(code -> new PhoneNumber(code, digits.substring(code.length())))
        .orElseThrow(
            () ->
                new InvalidDomainValueException("phone must start with a supported country code"));
  }

  /** Parses and normalizes Cameroon client phone input received at a public API edge. */
  public static PhoneNumber fromClientInput(String value) {
    if (value == null || value.isBlank() || value.length() > 32) {
      throw new InvalidDomainValueException(
          "client phone must be non-blank and at most 32 characters");
    }
    var normalized = value.trim().replaceAll("[\\s().-]", "");
    if (normalized.startsWith("00")) {
      normalized = normalized.substring(2);
    } else if (normalized.startsWith("+")) {
      normalized = normalized.substring(1);
    }
    if (normalized.startsWith("237")) {
      normalized = normalized.substring(3);
    } else if (normalized.length() == 10 && normalized.startsWith("0")) {
      normalized = normalized.substring(1);
    }
    if (!normalized.matches("[26]\\d{8}")) {
      throw new InvalidDomainValueException("client phone must be a Cameroon mobile number");
    }
    return new PhoneNumber("237", normalized);
  }

  /** The E.164 form persisted in the database, for example {@code +237699002001}. */
  public String value() {
    return "+" + countryCode + nationalNumber;
  }
}
