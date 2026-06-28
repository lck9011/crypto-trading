package com.aquariux.technical.assessment.trade.dto.response;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class TradeResponse {
    // TODO: What should you return after a trade is executed?

    private String status;
    private String pairName;
    private String tradeType;
    private BigDecimal quantity;
    private BigDecimal executionPrice;
    private BigDecimal totalAmount;
    private LocalDateTime tradeTime;

    public TradeResponse(String status, String pairName, String tradeType,
                         BigDecimal quantity, BigDecimal executionPrice, BigDecimal totalAmount, LocalDateTime tradeTime) {
        this.status = status;
        this.pairName = pairName;
        this.tradeType = tradeType;
        this.quantity = quantity;
        this.executionPrice = executionPrice;
        this.totalAmount = totalAmount;
        this.tradeTime = tradeTime;
    }
}