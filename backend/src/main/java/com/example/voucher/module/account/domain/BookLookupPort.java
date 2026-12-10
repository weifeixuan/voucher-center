package com.example.voucher.module.account.domain;

/** 查询当前租户下账套是否存在。 */
public interface BookLookupPort {

    boolean exists(Long bookId);
}
