package com.progressoft.datawarehouse.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class IngestionError {

    private int rowNumber;
    private String dealUniqueId;
    private ErrorType errorType;
    private String errorMessage;
    private String rawData;

    public enum ErrorType {
        VALIDATION,
        DUPLICATE,
        PARSE_ERROR
    }
}
