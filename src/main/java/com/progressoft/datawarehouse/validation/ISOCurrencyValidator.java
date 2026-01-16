package com.progressoft.datawarehouse.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Currency;
import java.util.Set;
import java.util.stream.Collectors;

public class ISOCurrencyValidator implements ConstraintValidator<ValidISOCurrency, String> {

    // Pre-computed set of valid ISO 4217 currency codes from Java's Currency class
    private static final Set<String> VALID_CURRENCY_CODES = Currency.getAvailableCurrencies()
            .stream()
            .map(Currency::getCurrencyCode)
            .collect(Collectors.toSet());

    @Override
    public void initialize(ValidISOCurrency constraintAnnotation) {
    }

    @Override
    public boolean isValid(String value, ConstraintValidatorContext context) {
        // Null/blank handled by @NotBlank
        if (value == null || value.isBlank()) {
            return true;
        }
        return VALID_CURRENCY_CODES.contains(value.trim().toUpperCase());
    }

    public static boolean isValidCurrencyCode(String currencyCode) {
        if (currencyCode == null || currencyCode.isBlank()) {
            return false;
        }
        return VALID_CURRENCY_CODES.contains(currencyCode.trim().toUpperCase());
    }
}
