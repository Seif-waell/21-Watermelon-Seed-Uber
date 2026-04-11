package com.team21.uber.user.repository;

import com.team21.uber.user.model.SavedAddress;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SavedAddressRepository extends JpaRepository<SavedAddress, Long> {
}