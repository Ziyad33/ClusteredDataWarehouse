package com.progressoft.datawarehouse.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.ArrayList;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class IngestionResult {

    private int totalRows;
    private int successfulRows;
    private int failedRows;
    private int duplicateRows;

    @Builder.Default
    private List<IngestionError> errors = new ArrayList<>();

    private String message;

    public void addError(IngestionError error) {
        if (this.errors == null) {
            this.errors = new ArrayList<>();
        }
        this.errors.add(error);
    }
}
