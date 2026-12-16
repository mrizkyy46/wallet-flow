package com.walletflow.wallet.config;

import com.walletflow.wallet.security.TokenBlacklistValidator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.security.converter.RsaKeyConverters;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.*;

import java.io.IOException;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;

@Configuration
public class JwtConfig {

    @Bean
    public RSAPublicKey rsaPublicKey(
            @Value("${jwt.public-key}") Resource resource
    ) throws IOException {
        try (var inputStream = resource.getInputStream()) {
            return RsaKeyConverters.x509().convert(inputStream);
        }
    }

    @Bean
    public RSAPrivateKey privateKey(
            @Value("${jwt.private-key}") Resource resource
    ) throws IOException {
        try (var inputStream = resource.getInputStream()) {
            return RsaKeyConverters.pkcs8().convert(inputStream);
        }
    }

    @Bean
    public JwtEncoder jwtEncoder(
            RSAPublicKey publicKey,
            RSAPrivateKey privateKey
    ) {
        return NimbusJwtEncoder
                .withKeyPair(publicKey, privateKey)
                .build();
    }

    @Bean
    public JwtDecoder jwtDecoder(
            RSAPublicKey publicKey,
            @Value("${jwt.issuer}") String issuer,
            @Value("${jwt.audience}") String audience,
            TokenBlacklistValidator blacklistValidator
    ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withPublicKey(publicKey)
                .build();

        var issuerValidator =
                JwtValidators.createDefaultWithIssuer(issuer);

        var audienceValidator =
                new JwtClaimValidator<java.util.List<String>>(
                        "aud",
                        audiences -> audiences != null
                                && audiences.contains(audience)
                );

        var standardValidator =
                new DelegatingOAuth2TokenValidator<>(
                        issuerValidator,
                        audienceValidator
                );

        decoder.setJwtValidator(jwt -> {
            var result = standardValidator.validate(jwt);

            if (result.hasErrors()) {
                return result;
            }

            return blacklistValidator.validate(jwt);
        });

        return decoder;
    }
}
