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

    AcctAccountRow findAccountById(@Param("tenantId") Long tenantId,
                                   @Param("bookId") Long bookId,
                                   @Param("accountId") Long accountId);

    AcctAccountRouteRow findRoute(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                                  @Param("dimCode") String dimCode, @Param("dimValue") String dimValue);

    AcctAccountRouteRow findRouteById(@Param("tenantId") Long tenantId,
                                      @Param("bookId") Long bookId,
                                      @Param("routeId") Long routeId);

    List<AcctAccountRow> findAccounts(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId);

    List<AcctAccountRow> findAccountsPage(@Param("tenantId") Long tenantId,
                                          @Param("bookId") Long bookId,
                                          @Param("accountCode") String accountCode,
                                          @Param("accountName") String accountName,
                                          @Param("offset") int offset,
                                          @Param("size") int size);

    long countAccounts(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                       @Param("accountCode") String accountCode,
                       @Param("accountName") String accountName);

    List<AcctAccountRouteRow> findRoutes(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId);

    List<AcctAccountRouteRow> findRoutesPage(@Param("tenantId") Long tenantId,
                                             @Param("bookId") Long bookId,
                                             @Param("routeDimCode") String routeDimCode,
                                             @Param("dimValueCode") String dimValueCode,
                                             @Param("accountCode") String accountCode,
                                             @Param("offset") int offset,
                                             @Param("size") int size);

    long countRoutes(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                     @Param("routeDimCode") String routeDimCode,
                     @Param("dimValueCode") String dimValueCode,
                     @Param("accountCode") String accountCode);

    long countRouteReferences(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                              @Param("accountCode") String accountCode);

    void insertAccount(Map<String, Object> row);

    void insertAccounts(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                        @Param("accounts") List<Map<String, Object>> accounts);

    void updateAccount(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                       @Param("accountId") Long accountId, @Param("accountName") String accountName,
                       @Param("parentCode") String parentCode,
                       @Param("assistRequired") String assistRequired);

    void deleteAccount(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                       @Param("accountId") Long accountId);

    void insertRoute(Map<String, Object> row);

    void updateRoute(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                     @Param("routeId") Long routeId,
                     @Param("routeDimCode") String routeDimCode,
                     @Param("dimValueCode") String dimValueCode,
                     @Param("accountCode") String accountCode);

    void deleteRoute(@Param("tenantId") Long tenantId, @Param("bookId") Long bookId,
                     @Param("routeId") Long routeId);
}
