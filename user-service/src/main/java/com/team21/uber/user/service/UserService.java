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
import com.team21.uber.user.repository.UserRepository;
import com.team21.uber.user.model.User;
import com.team21.uber.user.repository.SavedAddressRepository;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import com.team21.uber.user.dto.UserRideSummaryDTO;
import java.time.LocalDateTime;
import java.util.stream.Collectors;

import java.util.List;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final SavedAddressRepository savedAddressRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository repo,
                       SavedAddressRepository savedAddressRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = repo;
        this.savedAddressRepository = savedAddressRepository;
        this.passwordEncoder = passwordEncoder;
    }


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
        if (user.getRole() == null) {
            user.setRole(Role.RIDER);
        }
        user.setPassword(passwordEncoder.encode(user.getPassword()));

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
                .map(addr -> new SavedAddressDTO(
                        addr.getId(),
                        addr.getLabel(),
                        addr.getAddress(),
                        addr.getLatitude(),
                        addr.getLongitude(),
                        addr.getIsDefault(),
                        addr.getMetadata()
                ))
                .collect(Collectors.toList());

        return new UserProfileDTO(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPhone(),
                user.getPreferences(),
                addressDTOs,
                addressDTOs.size()
        );
    }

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


    public UserRideSummaryDTO getUserRideSummary(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found with id: " + userId));

        List<Object[]> results = userRepository.getRideSummaryByUserId(userId);

        if (results == null || results.isEmpty()) {
            return new UserRideSummaryDTO(user.getId(), user.getName(), 0, 0, 0, 0.0, 0.0);
        }

        Object[] result = results.get(0);

        return new UserRideSummaryDTO(
                ((Number) result[0]).longValue(),
                (String) result[1],
                ((Number) result[2]).intValue(),
                ((Number) result[3]).intValue(),
                ((Number) result[4]).intValue(),
                ((Number) result[5]).doubleValue(),
                ((Number) result[6]).doubleValue()
        );}

    public List<TopRiderDTO> getTopRiders(LocalDateTime startDate, LocalDateTime endDate, int limit) {

        if (startDate.isAfter(endDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "startDate must not be after endDate");
        }

        List<Object[]> results = userRepository.findTopRidersBySpending(startDate, endDate, limit);

        return results.stream().map(row -> new TopRiderDTO(
                ((Number) row[0]).longValue(),    // userId
                (String) row[1],                  // name
                ((Number) row[2]).doubleValue(),   // totalSpent
                ((Number) row[3]).longValue()      // rideCount
        )).collect(Collectors.toList());
    }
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
    @Transactional
    public User changeUserRole(Long id, Role newRole) {
        if (newRole == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role value");
        }
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        user.setRole(newRole);
        return userRepository.save(user);
    }
}