package com.team21.uber.user.repository;

import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface UserRepository extends JpaRepository<User, Long> {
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
