package com.example.voucher.module.auth.domain;

/** 密码哈希端口。 */
public interface PasswordHasher {

    String hash(String rawPassword);

    boolean matches(String rawPassword, String passwordHash);
}
