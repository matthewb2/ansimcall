package kr.ansimcall.lab.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "ansimcall.jwt")
public record JwtProperties(
        String secret,
        long accessTokenExpirySeconds,
        long refreshTokenExpirySeconds
) {
    public JwtProperties {
        if (secret == null || secret.isBlank()) {
            secret = "ansimcall-lab-dev-secret-change-this-in-production-32bytes-min";
        }
        if (accessTokenExpirySeconds <= 0) accessTokenExpirySeconds = 3600;
        if (refreshTokenExpirySeconds <= 0) refreshTokenExpirySeconds = 1209600; // 14d
    }
}
