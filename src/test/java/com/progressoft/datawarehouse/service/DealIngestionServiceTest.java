package com.progressoft.datawarehouse.service;

import com.progressoft.datawarehouse.dto.IngestionError;
import com.progressoft.datawarehouse.dto.IngestionResult;
import com.progressoft.datawarehouse.entity.Deal;
import com.progressoft.datawarehouse.repository.DealRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DealIngestionServiceTest {

    @Autowired
    private DealIngestionService ingestionService;

    @Autowired
    private DealRepository dealRepository;

    @BeforeEach
    void setUp() {
        dealRepository.deleteAll();
    }

    @Test
    @DisplayName("Should successfully import valid deals from CSV")
    void shouldImportValidDeals() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                DEAL-001,USD,EUR,2024-01-15T10:30:00,1500000.00
                DEAL-002,GBP,USD,2024-01-15T11:45:30,2500000.50
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(2, result.getTotalRows());
        assertEquals(2, result.getSuccessfulRows());
        assertEquals(0, result.getFailedRows());
        assertTrue(result.getErrors().isEmpty());

        List<Deal> savedDeals = dealRepository.findAll();
        assertEquals(2, savedDeals.size());
    }

    @Test
    @DisplayName("Should skip duplicate deals without failing batch")
    void shouldSkipDuplicates() {
        Deal existingDeal = Deal.builder()
                .dealUniqueId("DEAL-001")
                .fromCurrencyIsoCode("USD")
                .toCurrencyIsoCode("EUR")
                .dealTimestamp(java.time.LocalDateTime.now())
                .dealAmount(java.math.BigDecimal.valueOf(1000))
                .build();
        dealRepository.save(existingDeal);

        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                DEAL-001,USD,EUR,2024-01-15T10:30:00,1500000.00
                DEAL-002,GBP,USD,2024-01-15T11:45:30,2500000.50
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(2, result.getTotalRows());
        assertEquals(1, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());
        assertEquals(1, result.getDuplicateRows());

        assertEquals(1, result.getErrors().size());
        IngestionError error = result.getErrors().get(0);
        assertEquals(IngestionError.ErrorType.DUPLICATE, error.getErrorType());
        assertEquals("DEAL-001", error.getDealUniqueId());
    }

    @Test
    @DisplayName("Should reject invalid currency codes")
    void shouldRejectInvalidCurrencyCodes() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                DEAL-001,XYZ,EUR,2024-01-15T10:30:00,1500000.00
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(1, result.getTotalRows());
        assertEquals(0, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());

        IngestionError error = result.getErrors().get(0);
        assertEquals(IngestionError.ErrorType.VALIDATION, error.getErrorType());
        assertTrue(error.getErrorMessage().contains("currency"));
    }

    @Test
    @DisplayName("Should reject missing required fields")
    void shouldRejectMissingFields() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                ,USD,EUR,2024-01-15T10:30:00,1500000.00
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(1, result.getTotalRows());
        assertEquals(0, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());

        IngestionError error = result.getErrors().get(0);
        assertEquals(IngestionError.ErrorType.VALIDATION, error.getErrorType());
    }

    @Test
    @DisplayName("Should handle invalid timestamp format")
    void shouldRejectInvalidTimestamp() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                DEAL-001,USD,EUR,15-01-2024 10:30,1500000.00
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(1, result.getTotalRows());
        assertEquals(0, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());

        IngestionError error = result.getErrors().get(0);
        assertEquals(IngestionError.ErrorType.PARSE_ERROR, error.getErrorType());
        assertTrue(error.getErrorMessage().contains("timestamp"));
    }

    @Test
    @DisplayName("Should handle invalid amount format")
    void shouldRejectInvalidAmount() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                DEAL-001,USD,EUR,2024-01-15T10:30:00,not-a-number
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(1, result.getTotalRows());
        assertEquals(0, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());

        IngestionError error = result.getErrors().get(0);
        assertEquals(IngestionError.ErrorType.PARSE_ERROR, error.getErrorType());
    }

    @Test
    @DisplayName("Should achieve partial success - valid rows saved despite invalid ones")
    void shouldAchievePartialSuccess() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                DEAL-001,USD,EUR,2024-01-15T10:30:00,1500000.00
                DEAL-002,XYZ,EUR,2024-01-15T11:00:00,2000000.00
                DEAL-003,GBP,JPY,2024-01-15T12:00:00,3000000.00
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(3, result.getTotalRows());
        assertEquals(2, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());

        List<Deal> savedDeals = dealRepository.findAll();
        assertEquals(2, savedDeals.size());
        assertTrue(dealRepository.existsByDealUniqueId("DEAL-001"));
        assertFalse(dealRepository.existsByDealUniqueId("DEAL-002"));
        assertTrue(dealRepository.existsByDealUniqueId("DEAL-003"));
    }

    @Test
    @DisplayName("Should reject negative amounts")
    void shouldRejectNegativeAmounts() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                DEAL-001,USD,EUR,2024-01-15T10:30:00,-1500000.00
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(1, result.getTotalRows());
        assertEquals(0, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());

        IngestionError error = result.getErrors().get(0);
        assertEquals(IngestionError.ErrorType.VALIDATION, error.getErrorType());
        assertTrue(error.getErrorMessage().toLowerCase().contains("positive"));
    }

    @Test
    @DisplayName("Should reject future timestamps")
    void shouldRejectFutureTimestamps() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                DEAL-001,USD,EUR,2099-01-15T10:30:00,1500000.00
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(1, result.getTotalRows());
        assertEquals(0, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());

        IngestionError error = result.getErrors().get(0);
        assertEquals(IngestionError.ErrorType.VALIDATION, error.getErrorType());
        assertTrue(error.getErrorMessage().toLowerCase().contains("future"));
    }

    @Test
    @DisplayName("Should reject same currency for from and to")
    void shouldRejectSameCurrency() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                DEAL-001,USD,USD,2024-01-15T10:30:00,1500000.00
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(1, result.getTotalRows());
        assertEquals(0, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());

        IngestionError error = result.getErrors().get(0);
        assertEquals(IngestionError.ErrorType.VALIDATION, error.getErrorType());
        assertTrue(error.getErrorMessage().toLowerCase().contains("different"));
    }

    @Test
    @DisplayName("Should reject invalid deal ID format")
    void shouldRejectInvalidDealIdFormat() {
        String csv = """
                Deal Unique Id,From Currency ISO Code,To Currency ISO Code,Deal Timestamp,Deal Amount
                invalid-id,USD,EUR,2024-01-15T10:30:00,1500000.00
                """;

        MockMultipartFile file = new MockMultipartFile(
                "file", "deals.csv", "text/csv", csv.getBytes());

        IngestionResult result = ingestionService.processFile(file);

        assertEquals(1, result.getTotalRows());
        assertEquals(0, result.getSuccessfulRows());
        assertEquals(1, result.getFailedRows());

        IngestionError error = result.getErrors().get(0);
        assertEquals(IngestionError.ErrorType.VALIDATION, error.getErrorType());
        assertTrue(error.getErrorMessage().contains("Deal ID must match format"));
    }
}
