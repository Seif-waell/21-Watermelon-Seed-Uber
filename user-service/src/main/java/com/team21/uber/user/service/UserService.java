package com.team21.uber.user.service;

import com.team21.uber.ride.model.RideStatus;
import com.team21.uber.user.model.UserStatus;
import com.team21.uber.user.model.SavedAddress;
import com.team21.uber.user.repository.UserRepository;
import com.team21.uber.user.repository.SavedAddressRepository;
import com.team21.uber.ride.repository.RideRepository;
import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import jakarta.transaction.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final RideRepository rideRepository;
    private final SavedAddressRepository addressRepository;

    public UserService(UserRepository repo, RideRepository rideRepository, SavedAddressRepository addressRepository) {
        userRepository = repo;
        this.rideRepository = rideRepository;
        this.addressRepository = addressRepository;

    }
    @Transactional
    public User deactivateUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "User not found"
                ));

        List<RideStatus> activeStatuses = List.of(
                RideStatus.REQUESTED,
                RideStatus.ACCEPTED,
                RideStatus.IN_PROGRESS
        );

        boolean hasActiveRides = rideRepository.existsByUserIdAndStatusIn(id, activeStatuses);

        if (hasActiveRides) {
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
    @Transactional
    public User setDefaultSavedAddress(Long userId, Long addressId){
        SavedAddress address = addressRepository.findById(addressId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Address not Found"));

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not Found"));

        Long addressOwnerId = address.getUser().getId();
        if(!addressOwnerId.equals(userId)){
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST," Address doesn’t belong to this User");
        }

        List<SavedAddress> allSavedAddresses = user.getSavedAddresses();
        allSavedAddresses.forEach(addr -> addr.setDefault(addr.getId().equals(addressId)));
        addressRepository.saveAll(allSavedAddresses);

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

    public List<User> searchUsers(String name, String email, Role role) {
        if (isEmptyOrSpaces(name))  name = null;
        if (isEmptyOrSpaces(email)) email = null;

        if (name == null && email == null && role == null) {
            return new ArrayList<>();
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
}