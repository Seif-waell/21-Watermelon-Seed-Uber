//package com.team21.uber.ride.adapter;
//
//import java.util.Map;
//
//public class Neo4jRecordAdapter {
//
//    public Map<String, Object> adapt(org.neo4j.driver.Record record) {
//        Map<String, Object> result = new java.util.HashMap<>();
//        record.keys().forEach(key -> result.put(key, record.get(key).asObject()));
//        return result;
//    }
//}
package com.team21.uber.ride.adapter;

import com.team21.uber.ride.dto.DriverRecommendationDTO;
import org.neo4j.driver.Record;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Map;

/**
 * Adapter Pattern (DP-7): converts raw Neo4j results into usable types.
 *
 * Two overloads handle the two different Neo4j result shapes that arise
 * in this service:
 *
 *  1. adapt(Record)           — used by S3-F11's native driver queries,
 *                               converts a org.neo4j.driver.Record → Map<String,Object>.
 *
 *  2. adapt(Map<String,Object>) — used by S3-F12's Spring Data @Query results,
 *                               converts the projection map → DriverRecommendationDTO
 *                               via the Builder pattern.
 */
@Component
public class Neo4jRecordAdapter {

    // ------------------------------------------------------------------
    // Existing overload — keep exactly as-is for S3-F11 compatibility
    // ------------------------------------------------------------------

    /**
     * Converts a native Neo4j {@link Record} to a raw {@link Map}.
     * Used by S3-F11 when working with the native Neo4j driver directly.
     *
     * @param record a row returned by the native Neo4j driver
     * @return a flat Map of field name → unwrapped Java value
     */
    public Map<String, Object> adapt(Record record) {
        Map<String, Object> result = new HashMap<>();
        record.keys().forEach(key -> result.put(key, record.get(key).asObject()));
        return result;
    }

    // ------------------------------------------------------------------
    // New overload — for S3-F12 Spring Data @Query projections
    // ------------------------------------------------------------------

    /**
     * Converts a Spring Data Neo4j scalar-projection row (Map<String,Object>)
     * into a {@link DriverRecommendationDTO} using the Builder pattern.
     *
     * Expected keys in the map (from the S3-F12 @Query):
     *   driverId   — Long
     *   driverName — String
     *   vehicleType — String
     *   score       — Long (count of similar users)
     *
     * @param record one row from a Spring Data Neo4j @Query returning scalars
     * @return a populated DriverRecommendationDTO
     */
    public DriverRecommendationDTO adapt(Map<String, Object> record) {
        return DriverRecommendationDTO.builder()
                .driverId(toLong(record.get("driverId")))
                .name(toString(record.get("driverName")))
                .vehicleType(toString(record.get("vehicleType")))
                .score(toInt(record.get("score")))
                .build();
    }

    // ------------------------------------------------------------------
    // Private null-safe converters
    // ------------------------------------------------------------------

    private Long toLong(Object value) {
        if (value == null) return null;
        if (value instanceof Long l) return l;
        if (value instanceof Number n) return n.longValue();
        return Long.parseLong(value.toString());
    }

    private String toString(Object value) {
        return value == null ? "" : value.toString();
    }

    private int toInt(Object value) {
        if (value == null) return 0;
        if (value instanceof Number n) return n.intValue();
        return Integer.parseInt(value.toString());
    }
}