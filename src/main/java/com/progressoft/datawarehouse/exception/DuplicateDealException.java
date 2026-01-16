package com.progressoft.datawarehouse.exception;

public class DuplicateDealException extends RuntimeException {

    private final String dealUniqueId;

    public DuplicateDealException(String dealUniqueId) {
        super(String.format("Deal with ID '%s' already exists in the database", dealUniqueId));
        this.dealUniqueId = dealUniqueId;
    }

    public String getDealUniqueId() {
        return dealUniqueId;
    }
}
