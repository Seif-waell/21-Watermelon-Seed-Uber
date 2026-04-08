package com.team21.uber.user.service;




import com.team21.uber.user.dto.SavedAddressDTO;
import com.team21.uber.user.dto.UserProfileDTO;
import com.team21.uber.user.model.User;
import com.team21.uber.user.model.SavedAddress;
import com.team21.uber.user.repository.UserRepository;
import com.team21.uber.user.repository.SavedAddressRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final SavedAddressRepository savedAddressRepository;

    public UserService(UserRepository userRepository,
                       SavedAddressRepository savedAddressRepository) {
        this.userRepository = userRepository;
        this.savedAddressRepository = savedAddressRepository;
    }

    // ── CRUD ────────────────────────────────────────────────────────────────

    public User createUser(User user) {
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
        return userRepository.save(user);
    }

    public void deleteUser(Long id) {
        userRepository.deleteById(id);
    }

    //S1-F8: Get User Profile with Addresses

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
}