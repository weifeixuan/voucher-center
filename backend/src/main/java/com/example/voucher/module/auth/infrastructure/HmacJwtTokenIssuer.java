package com.example.voucher.module.auth.infrastructure;

import com.example.voucher.module.auth.domain.AuthenticatedUser;
import com.example.voucher.module.auth.domain.JwtTokenIssuer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

/** HS256 访问令牌签发实现。 */
@Component
public class HmacJwtTokenIssuer implements JwtTokenIssuer {

    private final JwtEncoder encoder;

    public HmacJwtTokenIssuer(@Value("${voucher.security.jwt-secret}") String secret) {
        byte[] keyBytes = secret.getBytes(StandardCharsets.UTF_8);
        if (keyBytes.length < 32) {
            throw new IllegalStateException("登录令牌签名密钥必须至少 32 个字符");
        }
        com.nimbusds.jose.jwk.OctetSequenceKey key =
                new com.nimbusds.jose.jwk.OctetSequenceKey.Builder(keyBytes).build();
        com.nimbusds.jose.jwk.source.ImmutableJWKSet<com.nimbusds.jose.proc.SecurityContext> source =
                new com.nimbusds.jose.jwk.source.ImmutableJWKSet<>(new com.nimbusds.jose.jwk.JWKSet(key));
        this.encoder = new NimbusJwtEncoder(source);
    }

    @Override
    public String issue(AuthenticatedUser user, Duration lifetime) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuedAt(now)
                .expiresAt(now.plus(lifetime))
                .subject(String.valueOf(user.userId()))
                .claim("tenantId", user.tenantId() == null ? "" : user.tenantId())
                .claim("userType", user.userType())
                .claim("permissions", user.permissions())
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}
