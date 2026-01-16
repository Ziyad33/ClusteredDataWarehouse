package com.progressoft.datawarehouse.controller;

import com.progressoft.datawarehouse.dto.IngestionError;
import com.progressoft.datawarehouse.dto.IngestionResult;
import com.progressoft.datawarehouse.service.DealIngestionService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(DealController.class)
class DealControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private DealIngestionService ingestionService;

    private static final String VALID_CSV_CONTENT = "Deal Unique Id,From Currency,To Currency\nDEAL-001,USD,EUR";

    @Test
    @DisplayName("Should return 200 OK for fully successful import")
    void shouldReturn200ForFullSuccess() throws Exception {
        IngestionResult result = IngestionResult.builder()
                .totalRows(5)
                .successfulRows(5)
                .failedRows(0)
                .duplicateRows(0)
                .message("Successfully imported all 5 deals")
                .build();

        when(ingestionService.processFile(any())).thenReturn(result);

        MockMultipartFile file = new MockMultipartFile(
                "file", "sample_deals.csv", "text/csv", VALID_CSV_CONTENT.getBytes());

        mockMvc.perform(multipart("/api/v1/deals/upload").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalRows").value(5))
                .andExpect(jsonPath("$.successfulRows").value(5))
                .andExpect(jsonPath("$.failedRows").value(0));
    }

    @Test
    @DisplayName("Should return 207 Multi-Status for partial success")
    void shouldReturn207ForPartialSuccess() throws Exception {
        IngestionResult result = IngestionResult.builder()
                .totalRows(5)
                .successfulRows(3)
                .failedRows(2)
                .duplicateRows(1)
                .errors(List.of(
                        IngestionError.builder()
                                .rowNumber(2)
                                .errorType(IngestionError.ErrorType.VALIDATION)
                                .errorMessage("Invalid currency")
                                .build()
                ))
                .message("Partial import: 3 successful, 2 failed")
                .build();

        when(ingestionService.processFile(any())).thenReturn(result);

        MockMultipartFile file = new MockMultipartFile(
                "file", "sample_deals.csv", "text/csv", VALID_CSV_CONTENT.getBytes());

        mockMvc.perform(multipart("/api/v1/deals/upload").file(file))
                .andExpect(status().isMultiStatus())
                .andExpect(jsonPath("$.successfulRows").value(3))
                .andExpect(jsonPath("$.failedRows").value(2))
                .andExpect(jsonPath("$.errors").isArray())
                .andExpect(jsonPath("$.errors[0].errorType").value("VALIDATION"));
    }

    @Test
    @DisplayName("Should return 400 for completely failed import")
    void shouldReturn400ForCompleteFailure() throws Exception {
        IngestionResult result = IngestionResult.builder()
                .totalRows(3)
                .successfulRows(0)
                .failedRows(3)
                .duplicateRows(0)
                .message("Import failed: all 3 rows had errors")
                .build();

        when(ingestionService.processFile(any())).thenReturn(result);

        MockMultipartFile file = new MockMultipartFile(
                "file", "sample_deals.csv", "text/csv", VALID_CSV_CONTENT.getBytes());

        mockMvc.perform(multipart("/api/v1/deals/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.totalRows").value(3))
                .andExpect(jsonPath("$.successfulRows").value(0));
    }

    @Test
    @DisplayName("Should reject empty file")
    void shouldRejectEmptyFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "sample_deals.csv", "text/csv", new byte[0]);

        mockMvc.perform(multipart("/api/v1/deals/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Uploaded file is empty"));
    }

    @Test
    @DisplayName("Should reject non-CSV file extension")
    void shouldRejectNonCsvFile() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "sample_deals.json", "application/json", "{\"data\": \"test\"}".getBytes());

        mockMvc.perform(multipart("/api/v1/deals/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid file type. Please upload a valid CSV file"));
    }

    @Test
    @DisplayName("Should reject binary content in CSV file")
    void shouldRejectBinaryContent() throws Exception {
        byte[] binaryContent = new byte[]{0x00, 0x01, 0x02, 0x03};
        MockMultipartFile file = new MockMultipartFile(
                "file", "sample_deals.csv", "text/csv", binaryContent);

        mockMvc.perform(multipart("/api/v1/deals/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid file type. Please upload a valid CSV file"));
    }

    @Test
    @DisplayName("Should reject file without CSV structure (no commas)")
    void shouldRejectFileWithoutCsvStructure() throws Exception {
        MockMultipartFile file = new MockMultipartFile(
                "file", "sample_deals.csv", "text/csv", "no commas here just text".getBytes());

        mockMvc.perform(multipart("/api/v1/deals/upload").file(file))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Invalid file type. Please upload a valid CSV file"));
    }

    @Test
    @DisplayName("Health check should return 200")
    void healthCheckShouldReturn200() throws Exception {
        mockMvc.perform(get("/api/v1/deals/health"))
                .andExpect(status().isOk())
                .andExpect(content().string("Healthy"));
    }
}
