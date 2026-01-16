package com.progressoft.datawarehouse.validation;

import com.progressoft.datawarehouse.dto.DealDTO;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class DifferentCurrenciesValidator implements ConstraintValidator<DifferentCurrencies, DealDTO> {

    @Override
    public boolean isValid(DealDTO dto, ConstraintValidatorContext context) {
        if (dto == null || dto.getFromCurrencyIsoCode() == null || dto.getToCurrencyIsoCode() == null) {
            return true;
        }
        return !dto.getFromCurrencyIsoCode().equalsIgnoreCase(dto.getToCurrencyIsoCode());
    }
}
