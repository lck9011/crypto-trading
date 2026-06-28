package com.aquariux.technical.assessment.trade;

import com.aquariux.technical.assessment.trade.dto.request.TradeRequest;
import com.aquariux.technical.assessment.trade.dto.response.TradeResponse;
import com.aquariux.technical.assessment.trade.entity.CryptoPair;
import com.aquariux.technical.assessment.trade.entity.CryptoPrice;
import com.aquariux.technical.assessment.trade.entity.Symbol;
import com.aquariux.technical.assessment.trade.entity.UserWallet;
import com.aquariux.technical.assessment.trade.enums.TradeType;
import com.aquariux.technical.assessment.trade.exception.TradeException;
import com.aquariux.technical.assessment.trade.mapper.*;
import com.aquariux.technical.assessment.trade.service.impl.TradeServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.when;

@SpringBootTest
class TradeApplicationTests {

	@Mock
	private TradeMapper tradeMapper;

	@Mock
	private CryptoPairMapper cryptoPairMapper;

	@Mock
	private CryptoPriceMapper cryptoPriceMapper;

	@Mock
	private UserWalletMapper userWalletMapper;

	@Mock
	private SymbolMapper symbolMapper;

	@Mock
	private AuditTrailMapper auditTrailMapper;

	@InjectMocks
	private TradeServiceImpl tradeService;

	private TradeRequest buyRequest;
	private CryptoPair mockPair;
	private CryptoPrice mockPrice;
	private UserWallet mockSourceWallet;
	private Symbol mockBaseSymbol;
	private Symbol mockQuoteSymbol;

	@BeforeEach
	void setUp() {
		buyRequest = new TradeRequest();
		buyRequest.setUserId(1L);
		buyRequest.setTradeType(TradeType.BUY);
		buyRequest.setPairName("BTCUSDT");
		buyRequest.setQuantity(new BigDecimal("0.5"));

		mockPair = new CryptoPair();
		mockPair.setId(10L);
		mockPair.setPairName("BTCUSDT");
		mockPair.setBaseSymbolId(1L);
		mockPair.setQuoteSymbolId(2L);

		mockPrice = new CryptoPrice();
		mockPrice.setId(100L);
		mockPrice.setAskPrice(new BigDecimal("50000.00"));
		mockPrice.setBidPrice(new BigDecimal("49900.00"));

		mockSourceWallet = new UserWallet();
		mockSourceWallet.setId(50L);
		mockSourceWallet.setBalance(new BigDecimal("30000.00"));

		mockBaseSymbol = new Symbol();
		mockBaseSymbol.setSymbol("BTC");

		mockQuoteSymbol = new Symbol();
		mockQuoteSymbol.setSymbol("USDT");
	}

	@Test
	void executeTrade_Success_BuyOrder() throws TradeException {
		TradeRequest buyRequest = new TradeRequest();
		buyRequest.setUserId(1L);
		buyRequest.setTradeType(TradeType.BUY);
		buyRequest.setPairName("BTCUSDT");
		buyRequest.setQuantity(new BigDecimal("0.5"));

		UserWallet mockUsdtWallet = new UserWallet();
		mockUsdtWallet.setId(50L);
		mockUsdtWallet.setBalance(new BigDecimal("30000.00"));

		when(cryptoPairMapper.findPairByName("BTCUSDT")).thenReturn(mockPair);
		when(cryptoPriceMapper.findLatestPriceByPairId(10L)).thenReturn(mockPrice);
		when(userWalletMapper.findWalletForUpdate(1L, 2L)).thenReturn(mockUsdtWallet);
		when(symbolMapper.findSymbolById(2L)).thenReturn(mockQuoteSymbol);
		when(symbolMapper.findSymbolById(1L)).thenReturn(mockBaseSymbol);
		when(userWalletMapper.findWalletForUpdate(1L, 1L)).thenReturn(null);

		TradeResponse response = tradeService.executeTrade(buyRequest);

		assertNotNull(response);
		assertEquals("SUCCESS", response.getStatus());
		assertEquals("BUY", response.getTradeType());
		assertEquals(0, new BigDecimal("25000.00").compareTo(response.getTotalAmount()));
	}

	@Test
	void executeTrade_Success_SellOrder() throws TradeException {
		TradeRequest sellRequest = new TradeRequest();
		sellRequest.setUserId(1L);
		sellRequest.setTradeType(TradeType.SELL);
		sellRequest.setPairName("BTCUSDT");
		sellRequest.setQuantity(new BigDecimal("2.0"));

		UserWallet mockBtcWallet = new UserWallet();
		mockBtcWallet.setId(60L);
		mockBtcWallet.setBalance(new BigDecimal("5.00"));

		UserWallet mockUsdtWallet = new UserWallet();
		mockUsdtWallet.setId(50L);
		mockUsdtWallet.setBalance(new BigDecimal("1000.00"));

		when(cryptoPairMapper.findPairByName("BTCUSDT")).thenReturn(mockPair);
		when(cryptoPriceMapper.findLatestPriceByPairId(10L)).thenReturn(mockPrice);

		when(userWalletMapper.findWalletForUpdate(1L, 1L)).thenReturn(mockBtcWallet);
		when(symbolMapper.findSymbolById(1L)).thenReturn(mockBaseSymbol);
		when(symbolMapper.findSymbolById(2L)).thenReturn(mockQuoteSymbol);
		when(userWalletMapper.findWalletForUpdate(1L, 2L)).thenReturn(mockUsdtWallet);

		TradeResponse response = tradeService.executeTrade(sellRequest);

		assertNotNull(response);
		assertEquals("SUCCESS", response.getStatus());
		assertEquals("SELL", response.getTradeType());
		assertEquals(new BigDecimal("49900.00"), response.getExecutionPrice());
		assertEquals(0, new BigDecimal("99800.00").compareTo(response.getTotalAmount()));
	}

	@Test
	void executeTrade_ThrowsException_WhenPairNotFound() {
		when(cryptoPairMapper.findPairByName("BTCUSDT")).thenReturn(null);

		TradeException exception = assertThrows(TradeException.class, () -> tradeService.executeTrade(buyRequest));
		assertTrue(exception.getMessage().contains("Trading pair not found"));
	}

	@Test
	void executeTrade_ThrowsException_WhenInsufficientBalance() {
		mockSourceWallet.setBalance(new BigDecimal("100.00"));

		when(cryptoPairMapper.findPairByName("BTCUSDT")).thenReturn(mockPair);
		when(cryptoPriceMapper.findLatestPriceByPairId(10L)).thenReturn(mockPrice);
		when(userWalletMapper.findWalletForUpdate(1L, 2L)).thenReturn(mockSourceWallet);
		when(symbolMapper.findSymbolById(2L)).thenReturn(mockQuoteSymbol);
		when(symbolMapper.findSymbolById(1L)).thenReturn(mockBaseSymbol);

		TradeException exception = assertThrows(TradeException.class, () -> tradeService.executeTrade(buyRequest));
		assertTrue(exception.getMessage().contains("Insufficient balance"));
	}

	@Test
	void executeTrade_ThrowsException_WhenQuantityIsZeroOrNegative() {
		buyRequest.setQuantity(new BigDecimal("-0.1"));
		TradeException exception = assertThrows(TradeException.class, () -> tradeService.executeTrade(buyRequest));
		assertTrue(exception.getMessage().contains("Quantity must be greater than zero"));
	}

}
