package com.aquariux.technical.assessment.trade.service.impl;

import com.aquariux.technical.assessment.trade.dto.internal.UserWalletDto;
import com.aquariux.technical.assessment.trade.dto.request.TradeRequest;
import com.aquariux.technical.assessment.trade.dto.response.TradeResponse;
import com.aquariux.technical.assessment.trade.entity.*;
import com.aquariux.technical.assessment.trade.enums.TradeType;
import com.aquariux.technical.assessment.trade.exception.TradeException;
import com.aquariux.technical.assessment.trade.mapper.*;
import com.aquariux.technical.assessment.trade.service.TradeServiceInterface;
import io.micrometer.common.util.StringUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class TradeServiceImpl implements TradeServiceInterface {

    private final TradeMapper tradeMapper;
    private final CryptoPairMapper cryptoPairMapper;
    private final CryptoPriceMapper cryptoPriceMapper;
    private final UserWalletMapper userWalletMapper;
    private final AuditTrailMapper auditTrailMapper;
    private final SymbolMapper symbolMapper;
    // Add additional beans here if needed for your implementation

    @Override
    @Transactional
    public TradeResponse executeTrade(TradeRequest tradeRequest) throws TradeException {
        // TODO: Implement the core trading engine
        // What should happen when a user executes a trade?
        validateTradeRequest(tradeRequest);

        CryptoPair pair = cryptoPairMapper.findPairByName(tradeRequest.getPairName());

        if (pair == null) {
            throw new TradeException("Trading pair not found: " + tradeRequest.getPairName());
        }

        CryptoPrice latestPrice = cryptoPriceMapper.findLatestPriceByPairId(pair.getId());

        if (latestPrice == null) {
            throw new TradeException("No valid price for " + tradeRequest.getPairName());
        }

        boolean isBuy = "BUY".equalsIgnoreCase(String.valueOf(tradeRequest.getTradeType()));
        BigDecimal executionPrice = isBuy ? latestPrice.getAskPrice() : latestPrice.getBidPrice();
        BigDecimal totalAmount = tradeRequest.getQuantity().multiply(executionPrice);

        Long baseAssetId = pair.getBaseSymbolId();
        Long quoteAssetId = pair.getQuoteSymbolId();

        Long sourceAssetId = isBuy ? quoteAssetId : baseAssetId;
        Long targetAssetId = isBuy ? baseAssetId : quoteAssetId;
        BigDecimal debitAmount = isBuy ? totalAmount : tradeRequest.getQuantity();
        BigDecimal creditAmount = isBuy ? tradeRequest.getQuantity() : totalAmount;

        UserWallet sourceWallet = userWalletMapper.findWalletForUpdate(tradeRequest.getUserId(), sourceAssetId);
        Symbol sourceSymbol = symbolMapper.findSymbolById(sourceAssetId);
        Symbol targetSymbol = symbolMapper.findSymbolById(targetAssetId);

        if (sourceWallet == null) {
            throw new TradeException("Wallet missing for source currency.");
        }

        if (sourceWallet.getBalance().compareTo(debitAmount) < 0) {
            throw new TradeException("Insufficient balance to execute this trade.");
        }

        tradeMapper.createNewTrade(tradeRequest.getUserId(), pair.getId(), String.valueOf(tradeRequest.getTradeType()),
                tradeRequest.getQuantity(), executionPrice, totalAmount, LocalDateTime.now());

        userWalletMapper.updateWalletBalance(sourceWallet.getId(), sourceWallet.getBalance().subtract(debitAmount), LocalDateTime.now());

        UserWallet targetWalletOpt = userWalletMapper.findWalletForUpdate(tradeRequest.getUserId(), targetAssetId);
        if (targetWalletOpt != null) {
            userWalletMapper.updateWalletBalance(targetWalletOpt.getId(), targetWalletOpt.getBalance().add(creditAmount), LocalDateTime.now());
        } else {
            userWalletMapper.createNewWallet(tradeRequest.getUserId(), targetAssetId, creditAmount, LocalDateTime.now());
        }

        String details;
        if (TradeType.BUY.equals(tradeRequest.getTradeType())) {
            details = String.format(
                    "User %d spent %s %s to acquire %s %s at an execution price of %s %s per unit.",
                    tradeRequest.getUserId(),
                    totalAmount.toPlainString(), sourceSymbol.getSymbol(),
                    tradeRequest.getQuantity().toPlainString(), targetSymbol.getSymbol(),
                    executionPrice.toPlainString(), sourceSymbol.getSymbol()
            );
        } else {
            details = String.format(
                    "User %d sold %s %s to receive %s %s at an execution price of %s %s per unit.",
                    tradeRequest.getUserId(),
                    tradeRequest.getQuantity().toPlainString(), sourceSymbol.getSymbol(),
                    totalAmount.toPlainString(), targetSymbol.getSymbol(),
                    executionPrice.toPlainString(), targetSymbol.getSymbol()
            );
        }

        auditTrailMapper.insertAuditTrail(
                "Trade",
                String.valueOf(tradeRequest.getTradeType()).toUpperCase(),
                tradeRequest.getUserId(),
                details,
                LocalDateTime.now()
        );

        return new TradeResponse(
                "SUCCESS",
                tradeRequest.getPairName(),
                String.valueOf(tradeRequest.getTradeType()).toUpperCase(),
                tradeRequest.getQuantity(),
                executionPrice,
                totalAmount,
                LocalDateTime.now()
        );
    }

    private void validateTradeRequest(TradeRequest tradeRequest) throws TradeException {
        if (tradeRequest.getUserId() == null) {
            throw new TradeException("Missing User ID");
        }

        if (StringUtils.isEmpty(String.valueOf(tradeRequest.getTradeType()))) {
            throw new TradeException("Missing Trade Type");
        }

        if (tradeRequest.getPairName() == null) {
            throw new TradeException("Missing Pair Name");
        }

        if (tradeRequest.getQuantity() == null) {
            throw new TradeException("Missing Quantity");
        }

        if (tradeRequest.getQuantity().compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new TradeException("Quantity must be greater than zero");
        }
    }
}