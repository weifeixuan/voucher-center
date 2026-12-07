package com.example.voucher.module.account.infrastructure.mapper;

import com.example.voucher.module.account.infrastructure.entity.AcctAccountRow;
import com.example.voucher.module.account.infrastructure.entity.AcctAccountRouteRow;
import com.example.voucher.module.account.infrastructure.entity.AcctBookRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface AccountMapper {

    AcctBookRow findBook(@Param("tenantId") Long tenantId, @Param("bookCode") String bookCode);

    AcctBookRow lockBook(@Param("id") Long id);

    AcctAccountRow findAccount(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                               @Param("accountCode") String accountCode);

    AcctAccountRouteRow findRoute(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                                  @Param("dimCode") String dimCode, @Param("dimValue") String dimValue);
}
