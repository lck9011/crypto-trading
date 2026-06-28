package com.aquariux.technical.assessment.trade.dto.request;

import com.aquariux.technical.assessment.trade.enums.TradeType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;

@Data
public class TradeRequest {
    @NotNull
    private Long userId;

    @NotNull
    private TradeType tradeType;

    @NotNull
    private String pairName;

    @NotNull(message = "Quantity cannot be null")
    private BigDecimal quantity;
    // TODO: What information do you need to execute a trade?
}