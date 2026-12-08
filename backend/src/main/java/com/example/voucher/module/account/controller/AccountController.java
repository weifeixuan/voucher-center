package com.example.voucher.module.account.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.account.infrastructure.mapper.AccountMapper;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/books/{bookId}")
public class AccountController {

    private final AccountMapper accountMapper;
    private final BookMapper bookMapper;
    private final ObjectMapper objectMapper;

    public AccountController(AccountMapper accountMapper, BookMapper bookMapper,
                             ObjectMapper objectMapper) {
        this.accountMapper = accountMapper;
        this.bookMapper = bookMapper;
        this.objectMapper = objectMapper;
    }

    public record SaveAccountRequest(@NotBlank String accountCode, @NotBlank String accountName,
                                     String parentCode, @NotBlank String balanceDirection,
                                     String assistRequired) {
    }

    public record ImportAccountsRequest(@NotEmpty @Valid List<AccountItem> accounts) {
        public record AccountItem(@NotBlank String accountCode, @NotBlank String accountName,
                                  String parentCode, @NotBlank String balanceDirection,
                                  String assistRequired) {
        }
    }

    public record SaveRouteRequest(@NotBlank String routeDimCode, @NotBlank String dimValueCode,
                                   @NotBlank String accountCode) {
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<List<Map<String, Object>>> list(@PathVariable Long bookId) {
        requireBook(bookId);
        return ApiResponse.ok(accountMapper.findAccounts(TenantContext.getTenantId(), bookId)
                .stream().map(this::toAccount).toList());
    }

    @PostMapping("/accounts")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Map<String, Object>> create(@PathVariable Long bookId,
                                                   @Valid @RequestBody SaveAccountRequest request) {
        requireBook(bookId);
        if (accountMapper.findAccount(TenantContext.getTenantId(), bookId,
                request.accountCode()) != null) {
            throw new BizException(ErrorCode.ACCOUNT_CODE_EXISTS,
                    "科目编码已存在：" + request.accountCode());
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", TenantContext.getTenantId());
        row.put("acctBookId", bookId);
        row.put("accountCode", request.accountCode());
        row.put("accountName", request.accountName());
        row.put("parentCode", request.parentCode());
        row.put("balanceDirection", request.balanceDirection());
        row.put("assistRequired", request.assistRequired());
        row.put("createBy", TenantContext.getUserId());
        accountMapper.insertAccount(row);
        return ApiResponse.ok(Map.of("accountId", ((Number) row.get("id")).longValue()));
    }

    @PostMapping("/accounts/import")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> importAccounts(@PathVariable Long bookId,
                                            @Valid @RequestBody ImportAccountsRequest request) {
        requireBook(bookId);
        List<Map<String, Object>> rows = request.accounts().stream()
                .peek(account -> {
                    if (accountMapper.findAccount(TenantContext.getTenantId(), bookId,
                            account.accountCode()) != null) {
                        throw new BizException(ErrorCode.ACCOUNT_CODE_EXISTS,
                                "科目编码已存在：" + account.accountCode());
                    }
                })
                .map(account -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("accountCode", account.accountCode());
                    row.put("accountName", account.accountName());
                    row.put("parentCode", account.parentCode());
                    row.put("balanceDirection", account.balanceDirection());
                    row.put("assistRequired", account.assistRequired());
                    row.put("createBy", TenantContext.getUserId());
                    return row;
                })
                .toList();
        accountMapper.insertAccounts(TenantContext.getTenantId(), bookId, rows);
        return ApiResponse.ok(null);
    }

    @PutMapping("/accounts/{accountId}")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> update(@PathVariable Long bookId, @PathVariable Long accountId,
                                    @Valid @RequestBody SaveAccountRequest request) {
        requireBook(bookId);
        accountMapper.updateAccount(accountId, request.accountName(), request.parentCode(),
                request.balanceDirection(), request.assistRequired());
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/accounts/{accountId}")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> delete(@PathVariable Long bookId, @PathVariable Long accountId) {
        requireBook(bookId);
        accountMapper.deleteAccount(accountId);
        return ApiResponse.ok(null);
    }

    @GetMapping("/routes")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<List<Map<String, Object>>> listRoutes(@PathVariable Long bookId) {
        requireBook(bookId);
        return ApiResponse.ok(accountMapper.findRoutes(TenantContext.getTenantId(), bookId)
                .stream().map(this::toRoute).toList());
    }

    @PostMapping("/routes")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Map<String, Object>> createRoute(@PathVariable Long bookId,
                                                        @Valid @RequestBody SaveRouteRequest request) {
        requireBook(bookId);
        requireAccount(bookId, request.accountCode());
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", TenantContext.getTenantId());
        row.put("acctBookId", bookId);
        row.put("routeDimCode", request.routeDimCode());
        row.put("dimValueCode", request.dimValueCode());
        row.put("accountCode", request.accountCode());
        row.put("createBy", TenantContext.getUserId());
        accountMapper.insertRoute(row);
        return ApiResponse.ok(Map.of("routeId", ((Number) row.get("id")).longValue()));
    }

    @PutMapping("/routes/{routeId}")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> updateRoute(@PathVariable Long bookId, @PathVariable Long routeId,
                                         @Valid @RequestBody SaveRouteRequest request) {
        requireBook(bookId);
        requireAccount(bookId, request.accountCode());
        accountMapper.updateRoute(routeId, request.accountCode());
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/routes/{routeId}")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> deleteRoute(@PathVariable Long bookId, @PathVariable Long routeId) {
        requireBook(bookId);
        accountMapper.deleteRoute(routeId);
        return ApiResponse.ok(null);
    }

    private void requireBook(Long bookId) {
        var book = bookMapper.findById(bookId);
        if (book == null || TenantContext.getTenantId() == null) {
            throw new BizException(ErrorCode.BOOK_NOT_FOUND, "账套不存在：" + bookId);
        }
    }

    private void requireAccount(Long bookId, String accountCode) {
        if (accountMapper.findAccount(TenantContext.getTenantId(), bookId, accountCode) == null) {
            throw new BizException(ErrorCode.ACCOUNT_NOT_FOUND, "科目不存在：" + accountCode);
        }
    }

    private Map<String, Object> toAccount(
            com.example.voucher.module.account.infrastructure.entity.AcctAccountRow row) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", row.getId());
        map.put("accountCode", row.getAccountCode());
        map.put("accountName", row.getAccountName());
        map.put("parentCode", row.getParentCode());
        map.put("balanceDirection", row.getBalanceDirection());
        map.put("assistRequired", row.getAssistRequired());
        return map;
    }

    private Map<String, Object> toRoute(
            com.example.voucher.module.account.infrastructure.entity.AcctAccountRouteRow row) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", row.getId());
        map.put("routeDimCode", row.getRouteDimCode());
        map.put("dimValueCode", row.getDimValueCode());
        map.put("accountCode", row.getAccountCode());
        return map;
    }
}
