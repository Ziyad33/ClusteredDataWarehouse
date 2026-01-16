package com.progressoft.datawarehouse.validation;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

class ISOCurrencyValidatorTest {

    private ISOCurrencyValidator validator;

    @BeforeEach
    void setUp() {
        validator = new ISOCurrencyValidator();
        validator.initialize(null);
    }

    @ParameterizedTest
    @ValueSource(strings = {"USD", "EUR", "GBP", "JPY", "CHF", "AUD", "CAD"})
    @DisplayName("Should accept valid ISO 4217 currency codes")
    void shouldAcceptValidCurrencyCodes(String currencyCode) {
        assertTrue(validator.isValid(currencyCode, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"usd", "eur", "gbp"})
    @DisplayName("Should accept lowercase currency codes (case-insensitive)")
    void shouldAcceptLowercaseCurrencyCodes(String currencyCode) {
        assertTrue(validator.isValid(currencyCode, null));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ABC", "XYZ", "123", "US", "USDD", "U$D"})
    @DisplayName("Should reject invalid currency codes")
    void shouldRejectInvalidCurrencyCodes(String currencyCode) {
        assertFalse(validator.isValid(currencyCode, null));
    }

    @Test
    @DisplayName("Should return true for null (let @NotBlank handle it)")
    void shouldReturnTrueForNull() {
        assertTrue(validator.isValid(null, null));
    }

    @Test
    @DisplayName("Should return true for blank (let @NotBlank handle it)")
    void shouldReturnTrueForBlank() {
        assertTrue(validator.isValid("   ", null));
    }

    @Test
    @DisplayName("Should accept currency with surrounding whitespace")
    void shouldAcceptCurrencyWithWhitespace() {
        assertTrue(validator.isValid(" USD ", null));
    }

    @Test
    @DisplayName("Static utility method should validate correctly")
    void staticUtilityMethodShouldWork() {
        assertTrue(ISOCurrencyValidator.isValidCurrencyCode("USD"));
        assertFalse(ISOCurrencyValidator.isValidCurrencyCode("XYZ"));
        assertFalse(ISOCurrencyValidator.isValidCurrencyCode(null));
        assertFalse(ISOCurrencyValidator.isValidCurrencyCode(""));
    }
}
