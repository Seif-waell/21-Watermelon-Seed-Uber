package com.team21.uber.ride.service;

import com.team21.uber.ride.adapter.Neo4jRecordAdapter;
import com.team21.uber.ride.cache.CacheService;
import com.team21.uber.ride.dto.DriverRecommendationDTO;
import com.team21.uber.ride.repository.UserNodeRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Collections;
import java.util.List;
import java.util.Map;

@Service
public class RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);

    private static final int     DEFAULT_LIMIT      = 5;
    private static final long    CACHE_TTL_MINUTES  = 5;
    private static final String  CACHE_PREFIX       = "ride-service::S3-F12::";
    private static final String  CACHE_PATTERN      = CACHE_PREFIX + "*";

    private final UserNodeRepository userNodeRepository;
    private final Neo4jRecordAdapter neo4jAdapter;
    private final CacheService       cacheService;

    @PersistenceContext
    private EntityManager entityManager;

    public RecommendationService(
            UserNodeRepository userNodeRepository,
            Neo4jRecordAdapter neo4jAdapter,
            CacheService cacheService) {
        this.userNodeRepository = userNodeRepository;
        this.neo4jAdapter       = neo4jAdapter;
        this.cacheService       = cacheService;
    }

    /**
     * S3-F12: Get Driver Recommendations for User.
     *
     * Cache key : "ride-service::S3-F12::{userId}::{limit}"
     * TTL       : 5 minutes
     * Invalidated by S3-F11 via invalidateAllRecommendationCaches()
     */
    @SuppressWarnings("unchecked")
    public List<DriverRecommendationDTO> getRecommendations(Long userId, Integer limit) {

        int resolvedLimit = (limit == null || limit <= 0) ? DEFAULT_LIMIT : limit;

        // 1. Check cache first
        String cacheKey = CACHE_PREFIX + userId + "::" + resolvedLimit;
        Object cached = cacheService.get(cacheKey);
        if (cached != null) {
            return (List<DriverRecommendationDTO>) cached;
        }

        // 2. Verify user exists in PostgreSQL (cross-service native SQL, M1 pattern)
        verifyUserExists(userId);

        // 3. Query Neo4j recommendation graph (soft dependency)
        List<Map<String, Object>> rawResults;
        try {
            rawResults = userNodeRepository.findRecommendationsForUser(userId, resolvedLimit);
        } catch (Exception ex) {
            log.warn("Neo4j unavailable for recommendations (userId={}): {}", userId, ex.getMessage());
            return Collections.emptyList();
        }

        // 4. Convert each Neo4j row through the Adapter → Builder chain
        List<DriverRecommendationDTO> result = rawResults.stream()
                .map(neo4jAdapter::adapt)
                .toList();

        // 5. Store in Redis (soft dependency — CacheService absorbs failures)
        cacheService.set(cacheKey, result, CACHE_TTL_MINUTES);

        return result;
    }

    /**
     * Wildcard-invalidates all S3-F12 cached results.
     * Called by S3-F11 after a new RODE_WITH edge is written to Neo4j,
     * so the next recommendation query reflects the updated graph immediately.
     */
    public void invalidateAllRecommendationCaches() {
        cacheService.evictByPattern(CACHE_PATTERN);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    private void verifyUserExists(Long userId) {
        try {
            Long count = ((Number) entityManager
                    .createNativeQuery("SELECT COUNT(*) FROM users WHERE id = ?1")
                    .setParameter(1, userId)
                    .getSingleResult()).longValue();

            if (count == 0) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "User not found: " + userId);
            }
        } catch (ResponseStatusException rse) {
            throw rse;
        } catch (Exception ex) {
            log.warn("PostgreSQL error verifying user {}: {}", userId, ex.getMessage());
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to verify user existence");
        }
    }
}