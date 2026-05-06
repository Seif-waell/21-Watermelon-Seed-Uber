package com.team21.uber.ride.auth;

import jakarta.annotation.PostConstruct;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Configuration;

/**
 * Spring bridge: reads jwt.* from application.yml (which already resolves
 * ${JWT_SECRET} env-var overrides) and pushes the resolved values into the
 * classical GoF singleton so JwtService always uses the same secret as every
 * other service in the cluster.
 */
@Configuration
public class JwtConfigBridge {

    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration-ms:86400000}")
    private long expirationMs;

    @PostConstruct
    public void init() {
        JwtConfigurationManager.initConfig(secret, expirationMs);
    }
}