package com.example.voucher.common.api;

import com.example.voucher.common.exception.BizException;
import com.example.voucher.common.exception.ErrorCode;

/** 统一分页参数。 */
public record PageParams(int page, int size) {

    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    public static PageParams of(Integer page, Integer size) {
        int pageNo = page == null ? 1 : page;
        int pageSize = size == null ? DEFAULT_SIZE : size;
        if (pageNo < 1) {
            throw new BizException(ErrorCode.PARAM_INVALID, "page 必须大于等于 1");
        }
        if (pageSize < 1 || pageSize > MAX_SIZE) {
            throw new BizException(ErrorCode.PARAM_INVALID, "size 必须在 1 到 100 之间");
        }
        return new PageParams(pageNo, pageSize);
    }

    public int offset() {
        return (page - 1) * size;
    }
}
