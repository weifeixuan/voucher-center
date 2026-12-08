package com.example.voucher.module.auth.domain;

import java.time.Duration;

/** 访问令牌签发端口。 */
public interface JwtTokenIssuer {

    String issue(AuthenticatedUser user, Duration lifetime);
}
