package com.team21.uber.user.service;

import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import com.team21.uber.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.List;
import com.team21.uber.user.model.SavedAddress;
import com.team21.uber.user.dto.TopRiderDTO;
import com.team21.uber.user.dto.UserProfileDTO;
import com.team21.uber.user.dto.SavedAddressDTO;
import com.team21.uber.user.model.UserStatus;
import com.team21.uber.user.repository.SavedAddressRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import com.team21.uber.user.dto.UserRideSummaryDTO;
import java.time.LocalDateTime;
import java.util.stream.Collectors;


import java.util.Map;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final SavedAddressRepository savedAddressRepository;

    public UserService(UserRepository repo,  SavedAddressRepository savedAddressRepository) {
        this.userRepository = repo;
        this.savedAddressRepository = savedAddressRepository;
    }

    //S1-F1
    public List<User> searchUsers(String name, String email, Role role) {
        if (isEmptyOrSpaces(name))  name = null;
        if (isEmptyOrSpaces(email)) email = null;

        if (name == null && email == null && role == null) {
            return userRepository.findAll();
        }
        String nameinlowercase;
        String emailinlowercase;
        if (name == null){
            nameinlowercase = null;
        }
        else{
            nameinlowercase = "%"+ name.toLowerCase()+"%";
        }
        if (email == null){
            emailinlowercase = null;
        }
        else{
            emailinlowercase = "%"+ email.toLowerCase()+"%";
        }

        return userRepository.searchUsers(nameinlowercase, emailinlowercase, role);
    }

    private boolean isEmptyOrSpaces(String value) {
        if (value == null) return true;
        return value.trim().length() == 0;
    }

    // FIX: Added missing rideRepository parameter to the constructor


    // ── CRUD ────────────────────────────────────────────────────────────────

    public User createUser(User user) {
        if (userRepository.existsByEmail(user.getEmail())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Email already exists"
            );
        }

        if (userRepository.existsByPhone(user.getPhone())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Phone already exists"
            );
        }

        return userRepository.save(user);
    }

    public User getUserById(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + id));
    }

    public List<User> getAllUsers() {
        return userRepository.findAll();
    }
    public User updateUser(Long id, User updated) {
        User user = getUserById(id);
        user.setName(updated.getName());
        user.setEmail(updated.getEmail());
        user.setPhone(updated.getPhone());
        user.setRole(updated.getRole());
        user.setStatus(updated.getStatus());
        user.setPreferences(updated.getPreferences());
        user.setEmail(updated.getEmail());
        user.setPhone(updated.getPhone());
        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    // S1-F8: Get User Profile with Addresses
    public UserProfileDTO getUserProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        List<SavedAddressDTO> addressDTOs = user.getSavedAddresses()
                .stream()
                .map(addr -> SavedAddressDTO.builder()
                        .id(addr.getId())
                        .label(addr.getLabel())
                        .address(addr.getAddress())
                        .latitude(addr.getLatitude())
                        .longitude(addr.getLongitude())
                        .isDefault(addr.getIsDefault())
                        .metadata(addr.getMetadata())
                        .build()
                )
                .collect(Collectors.toList());

        return UserProfileDTO.builder()
                .userId(user.getId())
                .name(user.getName())
                .email(user.getEmail())
                .phone(user.getPhone())
                .preferences(user.getPreferences())
                .savedAddresses(addressDTOs)
                .totalAddresses(addressDTOs.size())
                .build();

    }
    //S1-F4
    @Transactional
    public User deactivateUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        Long activeRideCount = userRepository.countActiveRidesByUserId(id);

        if (activeRideCount != null && activeRideCount > 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "User has active rides"
            );
        }

        user.setStatus(UserStatus.DEACTIVATED);
        return userRepository.save(user);
    }
    //S1-F5
    public List<User> filterUsersByPref(String key, Object value){
        if(key==null || value == null || key.isBlank())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Key or value is blank");

        List<User> allUsers = userRepository.findAll();
        List<User> filtered= allUsers.stream().filter((user) -> {
            Map<String, Object> prefs = user.getPreferences();

            if (prefs == null || !prefs.containsKey(key)) {
                return false;
            }
            Object userValue = prefs.get(key);
            return userValue.toString().equals(value.toString());
        }).toList();

        return filtered;
    }
    //S1-F9
    public List<User> getUsersByLanguageAndMinRides(String lang, Integer minRides) {
        if (lang == null || lang.trim().isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "lang must not be blank"
            );
        }

        if (minRides == null) {
            minRides = 0;
        }

        return userRepository.findUsersByLanguageAndMinCompletedRides(
                lang.trim(),
                minRides
        );
    }

    //S1-F3
    public UserRideSummaryDTO getUserRideSummary(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        List<Object[]> results = userRepository.getRideSummaryByUserId(userId);

        if (results == null || results.isEmpty()) {
            return UserRideSummaryDTO.builder()
                    .userId(user.getId())
                    .name(user.getName())
                    .totalRides(0)
                    .completedRides(0)
                    .cancelledRides(0)
                    .totalSpent(0.0)
                    .averageFare(0.0)
                    .build();        }

        Object[] result = results.get(0);

        return UserRideSummaryDTO.builder()
                .userId(((Number) result[0]).longValue())
                .name((String) result[1])
                .totalRides(((Number) result[2]).intValue())
                .completedRides(((Number) result[3]).intValue())
                .cancelledRides(((Number) result[4]).intValue())
                .totalSpent(((Number) result[5]).doubleValue())
                .averageFare(((Number) result[6]).doubleValue())
                .build();}
    //S1-F6
    public List<TopRiderDTO> getTopRiders(LocalDateTime startDate, LocalDateTime endDate, int limit) {

        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "startDate must not be after endDate");
        }

        List<Object[]> results = userRepository.findTopRidersBySpending(startDate, endDate, limit);

        return userRepository.findTopRidersBySpending(startDate, endDate, limit)
                .stream()
                .map(row -> TopRiderDTO.builder()
                        .userId(((Number) row[0]).longValue())
                        .name((String) row[1])
                        .totalSpent(((Number) row[2]).doubleValue())
                        .rideCount(((Number) row[3]).longValue())
                        .build()
                )
                .collect(Collectors.toList());
    }
    //S1-F7
    @Transactional
    public User setDefaultSavedAddress(Long userId, Long addressId){
        SavedAddress address = savedAddressRepository.findById(addressId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not Found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not Found"));

        Long addressOwnerId = address.getUser().getId();
        if(!addressOwnerId.equals(userId)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST," Address doesn’t belong to this User");
        }

        List<SavedAddress> allSavedAddresses = user.getSavedAddresses();
        allSavedAddresses.forEach(addr -> addr.setDefault(addr.getId().equals(addressId)));
        savedAddressRepository.saveAll(allSavedAddresses);

        return user;
    }
    //S1-F2
    public User updateUserPrefs(Long id, Map<String, Object> newPrefs){
        User user = userRepository.findById(id)
                .orElseThrow(
                        () -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "User not found"));

        Map<String, Object> preference = user.getPreferences();
        preference.putAll(newPrefs);
        user.setPreferences(preference);
        userRepository.save(user);
        return user;
    }

    public User save(User user) {
        return userRepository.save(user);
    }

}