package com.codewiththyrex.store.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "r2")
public record R2Properties(
        String accountId,
        String accessKeyId,
        String secretAccessKey,
        String bucket,
        String publicBaseUrl   // e.g. https://images.yourdomain.com (no trailing slash needed)
) {}
