package com.team21.uber.location.repository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public class DeliveryQueryRepositoryImpl implements DeliveryQueryRepository {

    @PersistenceContext
    private EntityManager entityManager;

    @Override
    public boolean driverExists(Long driverId) {
        if (!tableExists("drivers")) {
            return true;
        }
        return countByReferenceTable("drivers", driverId) > 0;
    }

    @Override
    public String findDriverName(Long driverId) {
        if (!tableExists("drivers")) {
            return "Driver " + driverId;
        }

        @SuppressWarnings("unchecked")
        List<String> names = entityManager.createNativeQuery("SELECT name FROM drivers WHERE id = :driverId")
                .setParameter("driverId", driverId)
                .getResultList();
        return names.isEmpty() ? "Driver " + driverId : names.getFirst();
    }

    @Override
    public String findDriverStatus(Long driverId) {
        if (!tableExists("drivers")) {
            return "AVAILABLE";
        }

        @SuppressWarnings("unchecked")
        List<String> statuses = entityManager.createNativeQuery("SELECT CAST(status AS TEXT) FROM drivers WHERE id = :driverId")
                .setParameter("driverId", driverId)
                .getResultList();
        return statuses.isEmpty() ? null : statuses.getFirst();
    }

    private boolean tableExists(String tableName) {
        Number count = (Number) entityManager.createNativeQuery("""
                        SELECT COUNT(*)
                        FROM information_schema.tables
                        WHERE table_schema = current_schema()
                          AND table_name = :tableName
                        """)
                .setParameter("tableName", tableName)
                .getSingleResult();
        return count.longValue() > 0;
    }

    private long countByReferenceTable(String tableName, Long referenceId) {
        Number count = (Number) entityManager.createNativeQuery(
                        "SELECT COUNT(*) FROM " + tableName + " WHERE id = :referenceId")
                .setParameter("referenceId", referenceId)
                .getSingleResult();
        return count.longValue();
    }
}