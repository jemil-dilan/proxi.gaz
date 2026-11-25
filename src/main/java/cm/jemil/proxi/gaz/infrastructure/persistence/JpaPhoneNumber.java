/*
 * Copyright (c) 2026 ProxiGaz
 * All rights reserved.
 */
package cm.jemil.proxi.gaz.infrastructure.persistence;

/**
 * A phone number as persistence stores it: dialling code and national number, written by {@link
 * PhoneNumberConverter}. {@link JpaMapper} translates it to and from the domain {@code
 * PhoneNumber}, so the stored format does not depend on the domain type.
 */
public record JpaPhoneNumber(String countryCode, String number) {}
