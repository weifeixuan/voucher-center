package com.example.voucher.module.account.infrastructure.mapper;

import com.example.voucher.module.account.infrastructure.entity.AcctAccountRow;
import com.example.voucher.module.account.infrastructure.entity.AcctAccountRouteRow;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;
import java.util.Map;

@Mapper
public interface AccountMapper {

    AcctAccountRow findAccount(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                               @Param("accountCode") String accountCode);

    AcctAccountRouteRow findRoute(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                                  @Param("dimCode") String dimCode, @Param("dimValue") String dimValue);

    List<AcctAccountRow> findAccounts(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId);

    List<AcctAccountRouteRow> findRoutes(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId);

    void insertAccount(Map<String, Object> row);

    void insertAccounts(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                        @Param("accounts") List<Map<String, Object>> accounts);

    void updateAccount(@Param("accountId") Long accountId, @Param("accountName") String accountName,
                       @Param("parentCode") String parentCode,
                       @Param("balanceDirection") String balanceDirection,
                       @Param("assistRequired") String assistRequired);

    void deleteAccount(@Param("accountId") Long accountId);

    void insertRoute(Map<String, Object> row);

    void updateRoute(@Param("routeId") Long routeId, @Param("accountCode") String accountCode);

    void deleteRoute(@Param("routeId") Long routeId);
}
