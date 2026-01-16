package com.progressoft.datawarehouse.dto;

import com.progressoft.datawarehouse.validation.DifferentCurrencies;
import com.progressoft.datawarehouse.validation.ValidISOCurrency;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@DifferentCurrencies
public class DealDTO {

    @NotBlank(message = "Deal Unique ID is required")
    @Pattern(regexp = "^[A-Z]{2,5}-\\d{3,10}$", message = "Deal ID must match format: XX-000 (e.g., DEAL-001, FX-12345)")
    private String dealUniqueId;

    @NotBlank(message = "From Currency ISO Code is required")
    @ValidISOCurrency(message = "From Currency must be a valid ISO 4217 currency code")
    private String fromCurrencyIsoCode;

    @NotBlank(message = "To Currency ISO Code is required")
    @ValidISOCurrency(message = "To Currency must be a valid ISO 4217 currency code")
    private String toCurrencyIsoCode;

    @NotNull(message = "Deal Timestamp is required")
    @PastOrPresent(message = "Deal Timestamp cannot be in the future")
    private LocalDateTime dealTimestamp;

    @NotNull(message = "Deal Amount is required")
    @Positive(message = "Deal Amount must be positive")
    private BigDecimal dealAmount;
}
