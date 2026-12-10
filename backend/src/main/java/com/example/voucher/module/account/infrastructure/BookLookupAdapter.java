package com.example.voucher.module.account.infrastructure;

import com.example.voucher.module.account.domain.BookLookupPort;
import com.example.voucher.module.tenant.infrastructure.mapper.BookMapper;
import org.springframework.stereotype.Component;

/** 用账套表实现科目模块的账套存在性查询。 */
@Component
public class BookLookupAdapter implements BookLookupPort {

    private final BookMapper bookMapper;

    public BookLookupAdapter(BookMapper bookMapper) {
        this.bookMapper = bookMapper;
    }

    @Override
    public boolean exists(Long bookId) {
        return bookMapper.findById(bookId) != null;
    }
}
