package com.progressoft.datawarehouse.service;

import com.progressoft.datawarehouse.dto.DealDTO;
import com.progressoft.datawarehouse.dto.IngestionError;
import com.progressoft.datawarehouse.dto.IngestionResult;
import com.progressoft.datawarehouse.entity.Deal;
import com.progressoft.datawarehouse.repository.DealRepository;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class DealIngestionService {

    private static final Logger log = LoggerFactory.getLogger(DealIngestionService.class);
    private static final String[] CSV_HEADERS = {
            "Deal Unique Id", "From Currency ISO Code", "To Currency ISO Code",
            "Deal Timestamp", "Deal Amount"
    };
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ISO_LOCAL_DATE_TIME;

    private final DealRepository dealRepository;
    private final Validator validator;

    public DealIngestionService(DealRepository dealRepository, Validator validator) {
        this.dealRepository = dealRepository;
        this.validator = validator;
    }

    public IngestionResult processFile(MultipartFile file) {
        log.info("Starting file ingestion: filename={}, size={} bytes", 
                file.getOriginalFilename(), file.getSize());

        IngestionResult result = IngestionResult.builder()
                .totalRows(0)
                .successfulRows(0)
                .failedRows(0)
                .duplicateRows(0)
                .build();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(file.getInputStream(), StandardCharsets.UTF_8));
             CSVParser csvParser = new CSVParser(reader, CSVFormat.DEFAULT
                     .builder()
                     .setHeader(CSV_HEADERS)
                     .setSkipHeaderRecord(true)
                     .setIgnoreEmptyLines(true)
                     .setTrim(true)
                     .build())) {

            int rowNumber = 1;

            for (CSVRecord record : csvParser) {
                rowNumber++;
                result.setTotalRows(result.getTotalRows() + 1);

                try {
                    processRecord(record, rowNumber, result);
                } catch (Exception e) {
                    log.error("Unexpected error processing row {}: {}", rowNumber, e.getMessage());
                    result.setFailedRows(result.getFailedRows() + 1);
                    result.addError(IngestionError.builder()
                            .rowNumber(rowNumber)
                            .errorType(IngestionError.ErrorType.PARSE_ERROR)
                            .errorMessage("Unexpected error: " + e.getMessage())
                            .rawData(record.toString())
                            .build());
                }
            }

        } catch (IOException e) {
            log.error("Failed to read CSV file: {}", e.getMessage());
            throw new IllegalArgumentException("Failed to read CSV file: " + e.getMessage());
        }

        result.setMessage(buildResultMessage(result));
        log.info("File ingestion complete: {}", result.getMessage());
        return result;
    }

    public IngestionResult processSingleDeal(DealDTO dto) {
        log.info("Processing single deal: dealId={}", dto.getDealUniqueId());

        IngestionResult result = IngestionResult.builder()
                .totalRows(1)
                .successfulRows(0)
                .failedRows(0)
                .duplicateRows(0)
                .build();

        processDealDTO(dto, 1, result);
        result.setMessage(buildResultMessage(result));
        log.info("Single deal processing complete: {}", result.getMessage());
        return result;
    }

    public IngestionResult processDeals(List<DealDTO> deals) {
        log.info("Starting batch import: count={}", deals.size());

        IngestionResult result = IngestionResult.builder()
                .totalRows(deals.size())
                .successfulRows(0)
                .failedRows(0)
                .duplicateRows(0)
                .build();

        int index = 0;
        for (DealDTO dto : deals) {
            index++;
            processDealDTO(dto, index, result);
        }

        result.setMessage(buildResultMessage(result));
        log.info("Batch import complete: {}", result.getMessage());
        return result;
    }

    private void processDealDTO(DealDTO dto, int index, IngestionResult result) {
        try {
            Set<ConstraintViolation<DealDTO>> violations = validator.validate(dto);
            if (!violations.isEmpty()) {
                String errors = violations.stream()
                        .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                        .collect(Collectors.joining("; "));
                log.warn("Index {}: Validation failed - {}", index, errors);
                result.setFailedRows(result.getFailedRows() + 1);
                result.addError(IngestionError.builder()
                        .rowNumber(index)
                        .dealUniqueId(dto.getDealUniqueId())
                        .errorType(IngestionError.ErrorType.VALIDATION)
                        .errorMessage(errors)
                        .build());
                return;
            }

            if (dealRepository.existsByDealUniqueId(dto.getDealUniqueId())) {
                log.debug("Index {}: Duplicate deal ID '{}'", index, dto.getDealUniqueId());
                result.setDuplicateRows(result.getDuplicateRows() + 1);
                result.setFailedRows(result.getFailedRows() + 1);
                result.addError(IngestionError.builder()
                        .rowNumber(index)
                        .dealUniqueId(dto.getDealUniqueId())
                        .errorType(IngestionError.ErrorType.DUPLICATE)
                        .errorMessage("Deal with this ID already exists")
                        .build());
                return;
            }

            saveDeal(dto);
            result.setSuccessfulRows(result.getSuccessfulRows() + 1);
            log.debug("Index {}: Successfully saved deal '{}'", index, dto.getDealUniqueId());

        } catch (Exception e) {
            log.error("Index {}: Unexpected error - {}", index, e.getMessage());
            result.setFailedRows(result.getFailedRows() + 1);
            result.addError(IngestionError.builder()
                    .rowNumber(index)
                    .dealUniqueId(dto.getDealUniqueId())
                    .errorType(IngestionError.ErrorType.PARSE_ERROR)
                    .errorMessage("Unexpected error: " + e.getMessage())
                    .build());
        }
    }

    private void processRecord(CSVRecord record, int rowNumber, IngestionResult result) {
        DealDTO dto;
        try {
            dto = parseRecord(record);
        } catch (Exception e) {
            log.warn("Row {}: Parse error - {}", rowNumber, e.getMessage());
            result.setFailedRows(result.getFailedRows() + 1);
            result.addError(IngestionError.builder()
                    .rowNumber(rowNumber)
                    .errorType(IngestionError.ErrorType.PARSE_ERROR)
                    .errorMessage(e.getMessage())
                    .rawData(record.toString())
                    .build());
            return;
        }

        Set<ConstraintViolation<DealDTO>> violations = validator.validate(dto);
        if (!violations.isEmpty()) {
            String errors = violations.stream()
                    .map(v -> v.getPropertyPath() + ": " + v.getMessage())
                    .collect(Collectors.joining("; "));
            log.warn("Row {}: Validation failed - {}", rowNumber, errors);
            result.setFailedRows(result.getFailedRows() + 1);
            result.addError(IngestionError.builder()
                    .rowNumber(rowNumber)
                    .dealUniqueId(dto.getDealUniqueId())
                    .errorType(IngestionError.ErrorType.VALIDATION)
                    .errorMessage(errors)
                    .build());
            return;
        }

        if (dealRepository.existsByDealUniqueId(dto.getDealUniqueId())) {
            log.debug("Row {}: Duplicate deal ID '{}'", rowNumber, dto.getDealUniqueId());
            result.setDuplicateRows(result.getDuplicateRows() + 1);
            result.setFailedRows(result.getFailedRows() + 1);
            result.addError(IngestionError.builder()
                    .rowNumber(rowNumber)
                    .dealUniqueId(dto.getDealUniqueId())
                    .errorType(IngestionError.ErrorType.DUPLICATE)
                    .errorMessage("Deal with this ID already exists")
                    .build());
            return;
        }

        saveDeal(dto);
        result.setSuccessfulRows(result.getSuccessfulRows() + 1);
        log.debug("Row {}: Successfully saved deal '{}'", rowNumber, dto.getDealUniqueId());
    }

    private DealDTO parseRecord(CSVRecord record) {
        String dealUniqueId = record.get("Deal Unique Id");
        String fromCurrency = record.get("From Currency ISO Code");
        String toCurrency = record.get("To Currency ISO Code");
        String timestampStr = record.get("Deal Timestamp");
        String amountStr = record.get("Deal Amount");

        LocalDateTime timestamp;
        try {
            timestamp = LocalDateTime.parse(timestampStr, TIMESTAMP_FORMATTER);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Invalid timestamp format. Expected ISO format (e.g., 2024-01-15T10:30:00)");
        }

        BigDecimal amount;
        try {
            amount = new BigDecimal(amountStr);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Invalid deal amount format. Must be a valid number");
        }

        return DealDTO.builder()
                .dealUniqueId(dealUniqueId)
                .fromCurrencyIsoCode(fromCurrency)
                .toCurrencyIsoCode(toCurrency)
                .dealTimestamp(timestamp)
                .dealAmount(amount)
                .build();
    }

    // REQUIRES_NEW ensures each deal is saved in its own transaction (no rollback of other deals on failure)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void saveDeal(DealDTO dto) {
        Deal deal = Deal.builder()
                .dealUniqueId(dto.getDealUniqueId())
                .fromCurrencyIsoCode(dto.getFromCurrencyIsoCode().toUpperCase())
                .toCurrencyIsoCode(dto.getToCurrencyIsoCode().toUpperCase())
                .dealTimestamp(dto.getDealTimestamp())
                .dealAmount(dto.getDealAmount())
                .build();

        dealRepository.save(deal);
    }

    private String buildResultMessage(IngestionResult result) {
        if (result.getFailedRows() == 0) {
            return String.format("Successfully imported all %d deals", result.getSuccessfulRows());
        } else if (result.getSuccessfulRows() == 0) {
            return String.format("Import failed: all %d rows had errors", result.getFailedRows());
        } else {
            return String.format("Partial import: %d successful, %d failed (%d duplicates)",
                    result.getSuccessfulRows(), result.getFailedRows(), result.getDuplicateRows());
        }
    }
}
