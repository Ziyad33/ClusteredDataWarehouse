package com.progressoft.datawarehouse.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = DifferentCurrenciesValidator.class)
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
public @interface DifferentCurrencies {
    String message() default "From and To currencies must be different";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
