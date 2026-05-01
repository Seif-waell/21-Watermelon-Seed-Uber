package com.team21.uber.user.repository;

import com.team21.uber.user.model.AuthEvent;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface AuthEventRepository extends MongoRepository<AuthEvent, String> {
    List<AuthEvent> findByUserIdOrderByTimestampDesc(Long userId);
}