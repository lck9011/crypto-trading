package com.aquariux.technical.assessment.trade.mapper;

import com.aquariux.technical.assessment.trade.dto.internal.UserWalletDto;
import com.aquariux.technical.assessment.trade.entity.CryptoPrice;
import com.aquariux.technical.assessment.trade.entity.UserWallet;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface UserWalletMapper {
    
    @Select("""
            SELECT s.symbol, s.name, uw.balance 
            FROM symbols s 
            INNER JOIN user_wallets uw ON s.id = uw.symbol_id AND uw.user_id = #{userId} 
            ORDER BY s.symbol
            """)
    List<UserWalletDto> findByUserId(Long userId);

    @Select("""
            SELECT * FROM user_wallets where user_id = #{userId} AND symbol_id = #{symbolId} FOR UPDATE
            """)
    UserWallet findWalletForUpdate(Long userId, Long symbolId);

    @Update("""
            UPDATE user_wallets SET balance = #{balance}, updated_at = #{updatedAt} WHERE id = #{id}
            """)
    void updateWalletBalance(Long id, BigDecimal balance, LocalDateTime updatedAt);

    @Insert("""
            INSERT INTO user_wallets (user_id, symbol_id, balance, update_at) 
            VALUES (#{userId}, #{symbolId}, #{balance}, #{updatedAt})
            """)
    void createNewWallet(Long userId, Long symbolId, BigDecimal balance, LocalDateTime updatedAt);
}