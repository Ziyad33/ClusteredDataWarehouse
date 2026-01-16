package com.progressoft.datawarehouse.exception;

import java.util.List;

public class InvalidDealException extends RuntimeException {

    private final List<String> validationErrors;

    public InvalidDealException(String message) {
        super(message);
        this.validationErrors = List.of(message);
    }

    public InvalidDealException(List<String> validationErrors) {
        super(String.join("; ", validationErrors));
        this.validationErrors = validationErrors;
    }

    public List<String> getValidationErrors() {
        return validationErrors;
    }
}
