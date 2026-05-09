package com.team21.uber.location.config;

import com.datastax.oss.driver.api.core.CqlSession;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;

import java.net.InetSocketAddress;

@Configuration
@ConditionalOnProperty(prefix = "spring.cassandra", name = "contact-points")
public class CassandraKeyspaceConfig {

    private static final Logger log = LoggerFactory.getLogger(CassandraKeyspaceConfig.class);
    private static final long WAIT_BUDGET_MS = 60_000L;
    private static final long RETRY_DELAY_MS = 2_000L;

    @Value("${spring.cassandra.contact-points:cassandra}")
    private String contactPoints;

    @Value("${spring.cassandra.port:9042}")
    private int port;

    @Value("${spring.cassandra.local-datacenter:datacenter1}")
    private String localDatacenter;

    @Value("${spring.cassandra.keyspace-name:uberks}")
    private String keyspace;

    @PostConstruct
    public void ensureKeyspace() {
        long deadline = System.currentTimeMillis() + WAIT_BUDGET_MS;
        Exception lastError = null;
        while (System.currentTimeMillis() < deadline) {
            try (CqlSession session = CqlSession.builder()
                    .addContactPoint(new InetSocketAddress(contactPoints, port))
                    .withLocalDatacenter(localDatacenter)
                    .build()) {
                session.execute("CREATE KEYSPACE IF NOT EXISTS " + keyspace
                        + " WITH replication = {'class':'SimpleStrategy','replication_factor':1}");
                ensureTrackingSchema(session);
                log.info("Cassandra keyspace '{}' ready", keyspace);
                return;
            } catch (Exception ex) {
                lastError = ex;
                log.warn("Cassandra not ready ({}): {}", contactPoints, ex.getMessage());
                try {
                    Thread.sleep(RETRY_DELAY_MS);
                } catch (InterruptedException ie) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
        log.error("Cassandra keyspace '{}' could not be ensured within {} ms",
                keyspace, WAIT_BUDGET_MS, lastError);
    }

    private void ensureTrackingSchema(CqlSession session) {
        session.execute("CREATE TABLE IF NOT EXISTS " + keyspace + ".location_tracking_events ("
                + "driver_id text, "
                + "timestamp timestamp, "
                + "tracking_id uuid, "
                + "latitude double, "
                + "longitude double, "
                + "accuracy double, "
                + "speed double, "
                + "heading double, "
                + "notes text, "
                + "PRIMARY KEY ((driver_id), timestamp, tracking_id)"
                + ") WITH CLUSTERING ORDER BY (timestamp DESC, tracking_id ASC)");
        addColumnIfMissing(session, "speed", "double");
        addColumnIfMissing(session, "heading", "double");
        addColumnIfMissing(session, "notes", "text");
        addColumnIfMissing(session, "accuracy", "double");
    }

    private void addColumnIfMissing(CqlSession session, String column, String cqlType) {
        try {
            session.execute("ALTER TABLE " + keyspace + ".location_tracking_events ADD " + column + " " + cqlType);
        } catch (Exception ignored) {
            // column already present
        }
    }
}
