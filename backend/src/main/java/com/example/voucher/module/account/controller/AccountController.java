package com.example.voucher.module.account.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.module.account.service.AccountApplicationService;
import com.example.voucher.module.account.service.dto.AccountCreatedResponse;
import com.example.voucher.module.account.service.dto.AccountListItemResponse;
import com.example.voucher.module.account.service.dto.AccountRouteCreatedResponse;
import com.example.voucher.module.account.service.dto.AccountRouteListItemResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/books/{bookId}")
public class AccountController {

    private final AccountApplicationService accountApplicationService;

    public AccountController(AccountApplicationService accountApplicationService) {
        this.accountApplicationService = accountApplicationService;
    }

    public record SaveAccountRequest(@NotBlank String accountCode, @NotBlank String accountName,
                                     String parentCode, String assistRequired) {
    }

    public record ImportAccountsRequest(@NotEmpty @Valid List<AccountItem> accounts) {
        public record AccountItem(@NotBlank String accountCode, @NotBlank String accountName,
                                  String parentCode, String assistRequired) {
        }
    }

    public record SaveRouteRequest(@NotBlank String routeDimCode, @NotBlank String dimValueCode,
                                   @NotBlank String accountCode) {
    }

    @GetMapping("/accounts")
    @PreAuthorize("hasAuthority('SCOPE_account:view')")
    public ApiResponse<PageResult<AccountListItemResponse>> list(
            @PathVariable Long bookId,
            @RequestParam(required = false) String accountCode,
            @RequestParam(required = false) String accountName,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(accountApplicationService.listAccounts(bookId, accountCode,
                accountName, page, size));
    }

    @PostMapping("/accounts")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<AccountCreatedResponse> create(
            @PathVariable Long bookId, @Valid @RequestBody SaveAccountRequest request) {
        return ApiResponse.ok(accountApplicationService.createAccount(bookId,
                request.accountCode(), request.accountName(), request.parentCode(),
                request.assistRequired()));
    }

    @PostMapping("/accounts/import")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> importAccounts(@PathVariable Long bookId,
                                            @Valid @RequestBody ImportAccountsRequest request) {
        accountApplicationService.importAccounts(bookId, request.accounts().stream()
                .map(account -> new AccountApplicationService.AccountInput(account.accountCode(),
                        account.accountName(), account.parentCode(), account.assistRequired()))
                .toList());
        return ApiResponse.ok(null);
    }

    @PutMapping("/accounts/{accountId}")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> update(@PathVariable Long bookId, @PathVariable Long accountId,
                                    @Valid @RequestBody SaveAccountRequest request) {
        accountApplicationService.updateAccount(bookId, accountId, request.accountName(),
                request.parentCode(), request.assistRequired());
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/accounts/{accountId}")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> delete(@PathVariable Long bookId, @PathVariable Long accountId) {
        accountApplicationService.deleteAccount(bookId, accountId);
        return ApiResponse.ok(null);
    }

    @GetMapping("/routes")
    @PreAuthorize("hasAuthority('SCOPE_route:view')")
    public ApiResponse<PageResult<AccountRouteListItemResponse>> listRoutes(
            @PathVariable Long bookId,
            @RequestParam(required = false) String routeDimCode,
            @RequestParam(required = false) String dimValueCode,
            @RequestParam(required = false) String accountCode,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(accountApplicationService.listRoutes(bookId, routeDimCode,
                dimValueCode, accountCode, page, size));
    }

    @PostMapping("/routes")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<AccountRouteCreatedResponse> createRoute(
            @PathVariable Long bookId, @Valid @RequestBody SaveRouteRequest request) {
        return ApiResponse.ok(accountApplicationService.createRoute(bookId,
                request.routeDimCode(), request.dimValueCode(), request.accountCode()));
    }

    @PutMapping("/routes/{routeId}")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> updateRoute(@PathVariable Long bookId, @PathVariable Long routeId,
                                         @Valid @RequestBody SaveRouteRequest request) {
        accountApplicationService.updateRoute(bookId, routeId, request.routeDimCode(),
                request.dimValueCode(), request.accountCode());
        return ApiResponse.ok(null);
    }

    @DeleteMapping("/routes/{routeId}")
    @PreAuthorize("hasAuthority('SCOPE_account:manage')")
    public ApiResponse<Void> deleteRoute(@PathVariable Long bookId, @PathVariable Long routeId) {
        accountApplicationService.deleteRoute(bookId, routeId);
        return ApiResponse.ok(null);
    }
}
