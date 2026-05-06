package com.team21.uber.ride.controller;

import com.team21.uber.ride.dto.DriverRecommendationDTO;
import com.team21.uber.ride.service.RecommendationService;

import io.jsonwebtoken.Claims;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;

import java.util.List;

/**
 * Controller for S3-F12: Get Driver Recommendations for User.
 *
 * Endpoint : GET /api/rides/recommendations?userId={id}&limit={n}
 * Auth      : Required (USER)
 * Ownership : caller's JWT uid claim must equal userId, OR role claim must be ADMIN.
 */
@RestController
@RequestMapping("/api/rides")
public class RecommendationController {

    private final RecommendationService recommendationService;

    public RecommendationController(RecommendationService recommendationService) {
        this.recommendationService = recommendationService;
    }

    /**
     * GET /api/rides/recommendations?userId={id}&limit={n}
     *
     * Ownership check (spec §10.3.3 step b):
     *   The authenticated caller's uid claim must equal userId,
     *   OR the caller's role claim must be ADMIN.
     *   Returns 403 otherwise.
     *
     * 404 if userId is not found in PostgreSQL.
     * Empty list (200) if no recommendations exist.
     */
    @GetMapping("/recommendations")
    public ResponseEntity<List<DriverRecommendationDTO>> getRecommendations(
            @RequestParam Long userId,
            @RequestParam(required = false) Integer limit) {

        // Extract claims set by JwtAuthenticationFilter into SecurityContext.
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        Claims claims = (Claims) auth.getDetails();

        Long callerUid   = claims.get("uid", Long.class);
        String callerRole = claims.get("role", String.class);

        // Ownership check: caller must be the target user OR an ADMIN.
        boolean isOwner = userId.equals(callerUid);
        boolean isAdmin = "ADMIN".equalsIgnoreCase(callerRole);

        if (!isOwner && !isAdmin) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Access denied: you can only view your own recommendations");
        }

        List<DriverRecommendationDTO> recommendations =
                recommendationService.getRecommendations(userId, limit);

        return ResponseEntity.ok(recommendations);
    }
}