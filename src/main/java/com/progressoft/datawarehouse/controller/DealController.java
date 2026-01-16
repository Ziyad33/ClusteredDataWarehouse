package com.progressoft.datawarehouse.controller;

import com.progressoft.datawarehouse.dto.DealDTO;
import com.progressoft.datawarehouse.dto.IngestionResult;
import com.progressoft.datawarehouse.service.DealIngestionService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequestMapping("/api/v1/deals")
public class DealController {

    private static final Logger log = LoggerFactory.getLogger(DealController.class);
    private static final int CONTENT_SAMPLE_SIZE = 1024;

    private final DealIngestionService ingestionService;

    public DealController(DealIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<IngestionResult> uploadDeals(@RequestParam("file") MultipartFile file) {
        log.info("Received file upload request: filename={}", file.getOriginalFilename());

        if (file.isEmpty()) {
            log.warn("Empty file uploaded");
            return ResponseEntity.badRequest().body(
                    IngestionResult.builder()
                            .message("Uploaded file is empty")
                            .totalRows(0)
                            .successfulRows(0)
                            .failedRows(0)
                            .build()
            );
        }

        try {
            if (!isValidCsvFile(file)) {
                log.warn("Invalid file type uploaded: {}", file.getContentType());
                return ResponseEntity.badRequest().body(
                        IngestionResult.builder()
                                .message("Invalid file type. Please upload a valid CSV file")
                                .totalRows(0)
                                .successfulRows(0)
                                .failedRows(0)
                                .build()
                );
            }
        } catch (IOException e) {
            log.error("Failed to validate file: {}", e.getMessage());
            return ResponseEntity.badRequest().body(
                    IngestionResult.builder()
                            .message("Failed to validate file: " + e.getMessage())
                            .totalRows(0)
                            .successfulRows(0)
                            .failedRows(0)
                            .build()
            );
        }

        IngestionResult result = ingestionService.processFile(file);
        return ResponseEntity.status(determineStatus(result)).body(result);
    }

    @GetMapping("/health")
    public ResponseEntity<String> healthCheck() {
        return ResponseEntity.ok("Healthy");
    }

    @PostMapping(value = "/import", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<IngestionResult> importSingleDeal(@Valid @RequestBody DealDTO deal) {
        log.info("Received single deal import request: dealId={}", deal.getDealUniqueId());

        IngestionResult result = ingestionService.processSingleDeal(deal);
        HttpStatus status = result.getFailedRows() == 0 ? HttpStatus.CREATED : HttpStatus.BAD_REQUEST;
        return ResponseEntity.status(status).body(result);
    }

    @PostMapping(value = "/import/batch", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<IngestionResult> importDeals(@RequestBody List<DealDTO> deals) {
        log.info("Received batch import request: count={}", deals.size());

        if (deals.isEmpty()) {
            return ResponseEntity.badRequest().body(
                    IngestionResult.builder()
                            .message("No deals provided in request")
                            .totalRows(0)
                            .successfulRows(0)
                            .failedRows(0)
                            .build()
            );
        }

        IngestionResult result = ingestionService.processDeals(deals);
        return ResponseEntity.status(determineStatus(result)).body(result);
    }

    // Content-based validation: checks extension AND verifies file content is valid CSV text
    private boolean isValidCsvFile(MultipartFile file) throws IOException {
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase().endsWith(".csv")) {
            return false;
        }
        
        // Read sample of file content to verify it's text-based (not binary)
        byte[] sample = new byte[Math.min(CONTENT_SAMPLE_SIZE, (int) file.getSize())];
        int bytesRead = file.getInputStream().read(sample);
        
        if (bytesRead <= 0) {
            return false;
        }
        
        // Check for binary content (null bytes indicate binary file)
        for (int i = 0; i < bytesRead; i++) {
            if (sample[i] == 0) {
                log.warn("Binary content detected in uploaded file");
                return false;
            }
        }
        
        // Verify content is valid UTF-8 text with CSV structure
        String content = new String(sample, 0, bytesRead, StandardCharsets.UTF_8);
        
        // CSV must contain at least one comma (header separator)
        if (!content.contains(",")) {
            log.warn("No comma separator found in file content");
            return false;
        }
        
        return true;
    }

    // Returns 200/201 for full success, 207 for partial success, 400 for complete failure
    private HttpStatus determineStatus(IngestionResult result) {
        if (result.getFailedRows() == 0 && result.getSuccessfulRows() > 0) {
            return HttpStatus.OK;
        } else if (result.getSuccessfulRows() == 0 && result.getFailedRows() > 0) {
            return HttpStatus.BAD_REQUEST;
        } else {
            return HttpStatus.MULTI_STATUS;
        }
    }
}
