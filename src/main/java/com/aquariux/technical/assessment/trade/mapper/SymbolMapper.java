package com.aquariux.technical.assessment.trade.mapper;

import com.aquariux.technical.assessment.trade.entity.Symbol;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface SymbolMapper {
    @Select("""
            SELECT * FROM symbols WHERE id = #{id} AND active = true
            """)
    Symbol findSymbolById(Long id);
}
