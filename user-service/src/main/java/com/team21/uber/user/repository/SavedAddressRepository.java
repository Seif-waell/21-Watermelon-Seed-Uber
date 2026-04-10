package com.team21.uber.user.repository;

import com.team21.uber.user.model.SavedAddress;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SavedAddressRepository extends JpaRepository<SavedAddress, Long> {

}
