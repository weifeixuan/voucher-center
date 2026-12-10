package com.example.voucher.module.voucher.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.module.voucher.service.VoucherQueryApplicationService;
import com.example.voucher.module.voucher.service.dto.VoucherDetailResponse;
import com.example.voucher.module.voucher.service.dto.VoucherListItemResponse;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

/** 凭证查询。 */
@RestController
@RequestMapping("/api/v1/vouchers")
public class VoucherController {

    private final VoucherQueryApplicationService voucherQueryApplicationService;

    public VoucherController(VoucherQueryApplicationService voucherQueryApplicationService) {
        this.voucherQueryApplicationService = voucherQueryApplicationService;
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_voucher:view')")
    public ApiResponse<PageResult<VoucherListItemResponse>> list(
            @RequestParam(required = false) String bookCode,
            @RequestParam(required = false) String voucherNo,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate postingDateFrom,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate postingDateTo,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(voucherQueryApplicationService.list(bookCode, voucherNo, status,
                postingDateFrom, postingDateTo, page, size));
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_voucher:view')")
    public ApiResponse<VoucherDetailResponse> detail(@PathVariable Long id) {
        return ApiResponse.ok(voucherQueryApplicationService.detail(id));
    }
}
