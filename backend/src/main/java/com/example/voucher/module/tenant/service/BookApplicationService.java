package com.example.voucher.module.tenant.service;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;
import com.example.voucher.module.tenant.infrastructure.entity.AcctBookRow;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import com.example.voucher.common.context.TenantContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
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

    public List<Map<String, Object>> list() {
        Long tenantId = currentTenantId();
        return bookMapper.findByTenant(tenantId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public void update(Long bookId, String bookName, String targetSystem, String status) {
        AcctBookRow book = requireBook(bookId);
        bookMapper.update(book.getId(), bookName, targetSystem, status);
    }

    private AcctBookRow requireBook(Long bookId) {
        Long tenantId = currentTenantId();
        AcctBookRow book = bookMapper.findById(bookId);
        if (book == null) {
            throw new BizException(ErrorCode.BOOK_NOT_FOUND, "账套不存在：" + bookId);
        }
        return book;
    }

    private Map<String, Object> toResponse(AcctBookRow row) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", row.getId());
        map.put("bookCode", row.getBookCode());
        map.put("bookName", row.getBookName());
        map.put("targetSystem", row.getTargetSystem());
        map.put("status", row.getStatus());
        return map;
    }

    private Long currentTenantId() {
        Long tenantId = TenantContext.getTenantId();
        if (tenantId == null) {
            throw new BizException(ErrorCode.TENANT_CONTEXT_MISSING, "缺少租户上下文");
        }
        return tenantId;
    }
}
