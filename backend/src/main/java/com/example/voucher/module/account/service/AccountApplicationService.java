package com.example.voucher.module.account.service;

import com.example.voucher.common.api.PageParams;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.account.domain.AccountReferenceCheckPort;
import com.example.voucher.module.account.domain.BookLookupPort;
import com.example.voucher.module.account.infrastructure.entity.AcctAccountRow;
import com.example.voucher.module.account.infrastructure.entity.AcctAccountRouteRow;
import com.example.voucher.module.account.infrastructure.mapper.AccountMapper;
import com.example.voucher.module.account.service.dto.AccountCreatedResponse;
import com.example.voucher.module.account.service.dto.AccountListItemResponse;
import com.example.voucher.module.account.service.dto.AccountRouteCreatedResponse;
import com.example.voucher.module.account.service.dto.AccountRouteListItemResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 科目和科目路由的应用编排。 */
@Service
public class AccountApplicationService {

    private final AccountMapper accountMapper;
    private final BookLookupPort bookLookupPort;
    private final AccountReferenceCheckPort accountReferenceCheckPort;

    public AccountApplicationService(AccountMapper accountMapper, BookLookupPort bookLookupPort,
                                     AccountReferenceCheckPort accountReferenceCheckPort) {
        this.accountMapper = accountMapper;
        this.bookLookupPort = bookLookupPort;
        this.accountReferenceCheckPort = accountReferenceCheckPort;
    }

    @Transactional(readOnly = true)
    public PageResult<AccountListItemResponse> listAccounts(Long bookId, String accountCode,
                                                            String accountName, Integer page,
                                                            Integer size) {
        Long tenantId = requireBook(bookId);
        PageParams params = PageParams.of(page, size);
        List<AcctAccountRow> rows = accountMapper.findAccountsPage(tenantId, bookId, accountCode,
                accountName, params.offset(), params.size());
        long total = accountMapper.countAccounts(tenantId, bookId, accountCode, accountName);
        return new PageResult<>(rows.stream().map(this::toAccountResponse).toList(), total,
                params.page(), params.size());
    }

    @Transactional
    public AccountCreatedResponse createAccount(Long bookId, String accountCode,
                                                String accountName, String parentCode,
                                                String assistRequired) {
        Long tenantId = requireBook(bookId);
        if (accountMapper.findAccount(tenantId, bookId, accountCode) != null) {
            throw new BizException(ErrorCode.ACCOUNT_CODE_EXISTS,
                    "科目编码已存在：" + accountCode);
        }
        Map<String, Object> row = accountRow(tenantId, bookId, accountCode, accountName,
                parentCode, assistRequired);
        accountMapper.insertAccount(row);
        return new AccountCreatedResponse(((Number) row.get("id")).longValue());
    }

    @Transactional
    public void importAccounts(Long bookId, List<AccountInput> accounts) {
        Long tenantId = requireBook(bookId);
        List<Map<String, Object>> rows = accounts.stream().map(account -> {
            if (accountMapper.findAccount(tenantId, bookId, account.accountCode()) != null) {
                throw new BizException(ErrorCode.ACCOUNT_CODE_EXISTS,
                        "科目编码已存在：" + account.accountCode());
            }
            return accountRow(tenantId, bookId, account.accountCode(), account.accountName(),
                    account.parentCode(), account.assistRequired());
        }).toList();
        accountMapper.insertAccounts(tenantId, bookId, rows);
    }

    @Transactional
    public void updateAccount(Long bookId, Long accountId, String accountName,
                              String parentCode, String assistRequired) {
        Long tenantId = requireBook(bookId);
        AcctAccountRow account = accountMapper.findAccountById(tenantId, bookId, accountId);
        if (account == null) {
            throw new BizException(ErrorCode.ACCOUNT_NOT_FOUND, "科目不存在：" + accountId);
        }
        accountMapper.updateAccount(tenantId, bookId, accountId, accountName, parentCode,
                assistRequired);
    }

    @Transactional
    public void deleteAccount(Long bookId, Long accountId) {
        Long tenantId = requireBook(bookId);
        AcctAccountRow account = accountMapper.findAccountById(tenantId, bookId, accountId);
        if (account == null) {
            throw new BizException(ErrorCode.ACCOUNT_NOT_FOUND, "科目不存在：" + accountId);
        }
        if (accountMapper.countRouteReferences(tenantId, bookId, account.getAccountCode()) > 0
                || accountReferenceCheckPort.isReferencedByTemplate(tenantId, bookId,
                account.getAccountCode())) {
            throw new BizException(ErrorCode.INVALID_STATE,
                    "科目已被模板或科目路由引用，不能删除：" + account.getAccountCode());
        }
        accountMapper.deleteAccount(tenantId, bookId, accountId);
    }

    @Transactional(readOnly = true)
    public PageResult<AccountRouteListItemResponse> listRoutes(Long bookId, String routeDimCode,
                                                               String dimValueCode,
                                                               String accountCode, Integer page,
                                                               Integer size) {
        Long tenantId = requireBook(bookId);
        PageParams params = PageParams.of(page, size);
        List<AcctAccountRouteRow> rows = accountMapper.findRoutesPage(tenantId, bookId,
                routeDimCode, dimValueCode, accountCode, params.offset(), params.size());
        long total = accountMapper.countRoutes(tenantId, bookId, routeDimCode, dimValueCode,
                accountCode);
        return new PageResult<>(rows.stream().map(this::toRouteResponse).toList(), total,
                params.page(), params.size());
    }

    @Transactional
    public AccountRouteCreatedResponse createRoute(Long bookId, String routeDimCode,
                                                   String dimValueCode, String accountCode) {
        Long tenantId = requireBook(bookId);
        requireAccount(tenantId, bookId, accountCode);
        requireRouteUnique(tenantId, bookId, routeDimCode, dimValueCode, null);
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", tenantId);
        row.put("acctBookId", bookId);
        row.put("routeDimCode", routeDimCode);
        row.put("dimValueCode", dimValueCode);
        row.put("accountCode", accountCode);
        row.put("createBy", TenantContext.getUserId());
        accountMapper.insertRoute(row);
        return new AccountRouteCreatedResponse(((Number) row.get("id")).longValue());
    }

    @Transactional
    public void updateRoute(Long bookId, Long routeId, String routeDimCode,
                            String dimValueCode, String accountCode) {
        Long tenantId = requireBook(bookId);
        requireAccount(tenantId, bookId, accountCode);
        requireRoute(tenantId, bookId, routeId);
        requireRouteUnique(tenantId, bookId, routeDimCode, dimValueCode, routeId);
        accountMapper.updateRoute(tenantId, bookId, routeId, routeDimCode, dimValueCode,
                accountCode);
    }

    @Transactional
    public void deleteRoute(Long bookId, Long routeId) {
        Long tenantId = requireBook(bookId);
        requireRoute(tenantId, bookId, routeId);
        accountMapper.deleteRoute(tenantId, bookId, routeId);
    }

    private Map<String, Object> accountRow(Long tenantId, Long bookId, String accountCode,
                                           String accountName, String parentCode,
                                           String assistRequired) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", tenantId);
        row.put("acctBookId", bookId);
        row.put("accountCode", accountCode);
        row.put("accountName", accountName);
        row.put("parentCode", parentCode);
        row.put("assistRequired", assistRequired);
        row.put("createBy", TenantContext.getUserId());
        return row;
    }

    private AccountListItemResponse toAccountResponse(AcctAccountRow row) {
        return new AccountListItemResponse(row.getId(), row.getAccountCode(),
                row.getAccountName(), row.getParentCode(), row.getAssistRequired());
    }

    private AccountRouteListItemResponse toRouteResponse(AcctAccountRouteRow row) {
        return new AccountRouteListItemResponse(row.getId(), row.getRouteDimCode(),
                row.getDimValueCode(), row.getAccountCode());
    }

    private void requireAccount(Long tenantId, Long bookId, String accountCode) {
        if (accountMapper.findAccount(tenantId, bookId, accountCode) == null) {
            throw new BizException(ErrorCode.ACCOUNT_NOT_FOUND, "科目不存在：" + accountCode);
        }
    }

    private void requireRoute(Long tenantId, Long bookId, Long routeId) {
        if (accountMapper.findRouteById(tenantId, bookId, routeId) == null) {
            throw new BizException(ErrorCode.ROUTE_NOT_FOUND, "科目路由不存在：" + routeId);
        }
    }

    private void requireRouteUnique(Long tenantId, Long bookId, String routeDimCode,
                                    String dimValueCode, Long routeId) {
        AcctAccountRouteRow existing = accountMapper.findRoute(tenantId, bookId, routeDimCode,
                dimValueCode);
        if (existing != null && !existing.getId().equals(routeId)) {
            throw new BizException(ErrorCode.ROUTE_EXISTS,
                    "科目路由已存在：" + routeDimCode + "=" + dimValueCode);
        }
    }

    private Long requireBook(Long bookId) {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING, "缺少租户上下文");
        }
        if (!bookLookupPort.exists(bookId)) {
            throw new BizException(ErrorCode.BOOK_NOT_FOUND, "账套不存在：" + bookId);
        }
        return tenantId;
    }

    /** 批量导入的科目输入。 */
    public record AccountInput(String accountCode, String accountName, String parentCode,
                               String assistRequired) {
    }
}
