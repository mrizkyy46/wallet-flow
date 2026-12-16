package com.walletflow.wallet.security;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

    private static final String KEY_PREFIX = "jwt:blacklist:";

    private final StringRedisTemplate redisTemplate;

    public void revoke(Jwt jwt) {

        Duration ttl = Duration.between(
                Instant.now(),
                jwt.getExpiresAt().plusSeconds(60)
        );

        if (ttl.isNegative() || ttl.isZero()) {
            return;
        }

        redisTemplate.opsForValue().set(
                KEY_PREFIX + jwt.getId(),
                "REVOKED",
                ttl
        );
    }
}