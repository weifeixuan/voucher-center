package com.example.voucher.module.tenant.controller;

import com.example.voucher.common.api.ApiResponse;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.module.tenant.service.BookApplicationService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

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
    public ApiResponse<Map<String, Object>> create(@RequestBody SaveBookRequest request) {
        Long id = bookApplicationService.create(request.bookCode(), request.bookName(),
                request.targetSystem());
        return ApiResponse.ok(Map.of("bookId", id));
    }

    @GetMapping
    @PreAuthorize("hasAuthority('SCOPE_book:manage')")
    public ApiResponse<List<Map<String, Object>>> list() {
        return ApiResponse.ok(bookApplicationService.list());
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAuthority('SCOPE_book:manage')")
    public ApiResponse<Void> update(@PathVariable Long id,
                                    @RequestBody SaveBookRequest request) {
        bookApplicationService.update(id, request.bookName(), request.targetSystem(),
                request.status() == null ? "ENABLED" : request.status());
        return ApiResponse.ok(null);
    }
}
