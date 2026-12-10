package com.example.voucher.module.tenant.service;

import com.example.voucher.common.api.PageParams;
import com.example.voucher.common.api.PageResult;
import com.example.voucher.common.enums.TargetSystem;
import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.tenant.infrastructure.entity.AcctBookRow;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import com.example.voucher.common.context.TenantContext;
import com.example.voucher.module.tenant.service.dto.BookListItemResponse;
import com.example.voucher.module.tenant.service.dto.BookMetadataResponse;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

@Service
public class BookApplicationService {

    private final BookMapper bookMapper;

    public BookApplicationService(BookMapper bookMapper) {
        this.bookMapper = bookMapper;
    }

    @Transactional
    public Long create(String bookCode, String bookName, String targetSystem) {
        Long tenantId = currentTenantId();
        TargetSystem.fromCode(targetSystem);
        if (bookMapper.findBook(tenantId, bookCode) != null) {
            throw new BizException(ErrorCode.BOOK_CODE_EXISTS, "账套编码已存在：" + bookCode);
        }
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("tenantId", tenantId);
        row.put("bookCode", bookCode);
        row.put("bookName", bookName);
        row.put("targetSystem", targetSystem);
        row.put("status", "ENABLED");
        row.put("createBy", TenantContext.getUserId());
        bookMapper.insert(row);
        return ((Number) row.get("id")).longValue();
    }

    @Transactional(readOnly = true)
    public PageResult<BookListItemResponse> list(String bookCode, String bookName,
                                                 String targetSystem, String status,
                                                 Integer page, Integer size) {
        Long tenantId = currentTenantId();
        PageParams params = PageParams.of(page, size);
        var rows = bookMapper.findPage(tenantId, bookCode, bookName, targetSystem, status,
                params.offset(), params.size());
        long total = bookMapper.countPage(tenantId, bookCode, bookName, targetSystem, status);
        return new PageResult<>(rows.stream().map(this::toResponse).toList(), total,
                params.page(), params.size());
    }

    @Transactional
    public void update(Long bookId, String bookName, String targetSystem, String status) {
        AcctBookRow book = requireBook(bookId);
        TargetSystem.fromCode(targetSystem);
        String nextStatus = status == null ? book.getStatus() : status;
        requireStatus(nextStatus);
        bookMapper.update(book.getId(), bookName, targetSystem, nextStatus);
    }

    @Transactional(readOnly = true)
    public BookMetadataResponse metadata() {
        Long tenantId = currentTenantId();
        return new BookMetadataResponse(
                Arrays.stream(TargetSystem.values())
                        .map(value -> new BookMetadataResponse.Option(value.name(), value.desc()))
                        .toList(),
                bookMapper.findOptions(tenantId).stream()
                        .map(row -> new BookMetadataResponse.BookOption(row.getId(),
                                row.getBookCode(), row.getBookName()))
                        .toList());
    }

    private AcctBookRow requireBook(Long bookId) {
        Long tenantId = currentTenantId();
        AcctBookRow book = bookMapper.findById(bookId);
        if (book == null) {
            throw new BizException(ErrorCode.BOOK_NOT_FOUND, "账套不存在：" + bookId);
        }
        return book;
    }

    private BookListItemResponse toResponse(AcctBookRow row) {
        return new BookListItemResponse(row.getId(), row.getBookCode(), row.getBookName(),
                row.getTargetSystem(), TargetSystem.fromCode(row.getTargetSystem()).desc(),
                row.getStatus());
    }

    private void requireStatus(String status) {
        if (!"ENABLED".equals(status) && !"DISABLED".equals(status)) {
            throw new BizException(ErrorCode.PARAM_INVALID, "状态不合法");
        }
    }

    private Long currentTenantId() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING, "缺少租户上下文");
        }
        return tenantId;
    }
}
