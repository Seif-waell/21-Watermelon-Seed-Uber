package com.team21.uber.user.repository;

import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface UserRepository extends JpaRepository<User, Long> {
    @Query(value = """
        SELECT u.*
        FROM users u
        JOIN rides r ON r.user_id = u.id
        WHERE u.preferences ->> 'language' = :lang
          AND r.status = 'COMPLETED'
        GROUP BY u.id
        HAVING COUNT(r.id) >= :minRides
        """, nativeQuery = true)
    List<User> findUsersByLanguageAndMinCompletedRides(
            @Param("lang") String lang,
            @Param("minRides") Integer minRides
    );

    @Query("""
    SELECT u FROM User u
    WHERE
        (:name IS NULL OR LOWER(u.name) LIKE :name)
        AND
        (:email IS NULL OR LOWER(u.email) LIKE :email)
        AND
        (:role IS NULL OR u.role = :role)
""")
    List<User> searchUsers(
            @Param("name") String name,
            @Param("email") String email,
            @Param("role") Role role
    );
}