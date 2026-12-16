package com.walletflow.transaction.security;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataAccessException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class TokenBlacklistValidator
        implements OAuth2TokenValidator<Jwt> {

    private static final String KEY_PREFIX = "jwt:blacklist:";

    private final StringRedisTemplate redisTemplate;

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {

        if (jwt.getId() == null
                || jwt.getId().isBlank()
                || jwt.getExpiresAt() == null
                || jwt.getSubject() == null) {
            return invalidToken();
        }

        try {
            Boolean revoked = redisTemplate.hasKey(
                    KEY_PREFIX + jwt.getId()
            );

            if (!Boolean.FALSE.equals(revoked)) {
                return invalidToken();
            }

            return OAuth2TokenValidatorResult.success();

        } catch (DataAccessException exception) {
            log.error("Unable to verify token revocation", exception);
            return invalidToken();
        }
    }

    private OAuth2TokenValidatorResult invalidToken() {
        return OAuth2TokenValidatorResult.failure(
                new OAuth2Error(
                        "invalid_token",
                        "Token is invalid or revoked",
                        null
                )
        );
    }
}