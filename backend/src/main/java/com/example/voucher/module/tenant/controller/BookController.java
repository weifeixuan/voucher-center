package com.example.voucher.module.tenant.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.module.tenant.service.BookApplicationService;
import com.example.voucher.module.tenant.service.dto.BookCreatedResponse;
import com.example.voucher.module.tenant.service.dto.BookListItemResponse;
import com.example.voucher.module.tenant.service.dto.BookMetadataResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/books")
public class BookController {

    private final BookApplicationService bookApplicationService;

    public BookController(BookApplicationService bookApplicationService) {
        this.bookApplicationService = bookApplicationService;
    }

    public record SaveBookRequest(@NotBlank String bookCode, @NotBlank String bookName,
                                  @NotBlank String targetSystem, String status) {
    }

    @PostMapping
    @PreAuthorize("hasAuthority('SCOPE_book:manage')")
    public ApiResponse<BookCreatedResponse> create(@Valid @RequestBody SaveBookRequest request) {
        Long id = bookApplicationService.create(request.bookCode(), request.bookName(),
                request.targetSystem());
        return ApiResponse.ok(new BookCreatedResponse(id));
    }

    @GetMapping("/options")
    @PreAuthorize("hasAnyAuthority('SCOPE_book:view','SCOPE_account:view','SCOPE_route:view')")
    public ApiResponse<BookMetadataResponse> options() {
        return ApiResponse.ok(bookApplicationService.metadata());
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_book:view')")
    public ApiResponse<PageResult<BookListItemResponse>> list(
            @RequestParam(required = false) String bookCode,
            @RequestParam(required = false) String bookName,
            @RequestParam(required = false) String targetSystem,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) Integer page,
            @RequestParam(required = false) Integer size) {
        return ApiResponse.ok(bookApplicationService.list(bookCode, bookName, targetSystem,
                status, page, size));
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_book:manage')")
    public ApiResponse<Void> update(@PathVariable Long id,
                                    @Valid @RequestBody SaveBookRequest request) {
        bookApplicationService.update(id, request.bookName(), request.targetSystem(),
                request.status());
        return ApiResponse.ok(null);
    }
}
