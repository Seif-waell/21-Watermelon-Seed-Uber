package com.team21.uber.ride.auth;

/**
 * Classical GoF Singleton — NOT a Spring bean (@Component absent).
 * Config is pushed in by a Spring @Configuration bridge on startup,
 * so application.yml values and env-var overrides are both respected.
 */
public final class JwtConfigurationManager {

    private static volatile JwtConfigurationManager instance;

    private volatile String secret;
    private volatile long expirationMs;

    private JwtConfigurationManager() {
        // Fallback defaults — overwritten by initConfig() during Spring startup
        String envSecret = System.getenv("JWT_SECRET");
        this.secret = (envSecret != null && !envSecret.isBlank())
                ? envSecret
                : "dev-only-secret-change-me-32-chars-minimum-1234567890ABCDEF";

        String envExp = System.getenv("JWT_EXPIRATION_MS");
        long parsedExp = 86_400_000L;
        if (envExp != null && !envExp.isBlank()) {
            try { parsedExp = Long.parseLong(envExp); }
            catch (NumberFormatException ignored) {}
        }
        this.expirationMs = parsedExp;
    }

    public static JwtConfigurationManager getInstance() {
        JwtConfigurationManager local = instance;
        if (local == null) {
            synchronized (JwtConfigurationManager.class) {
                local = instance;
                if (local == null) {
                    instance = local = new JwtConfigurationManager();
                }
            }
        }
        return local;
    }

    /**
     * Called once by JwtConfigBridge @PostConstruct.
     * Overwrites env-var defaults with the resolved Spring value,
     * which already merges application.yml + env-var overrides.
     */
    public static void initConfig(String secret, long expirationMs) {
        getInstance().secret = secret;
        getInstance().expirationMs = expirationMs;
    }

    public String getSecret() { return secret; }
    public long getExpirationMs() { return expirationMs; }
}