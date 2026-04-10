package com.team21.uber.user.dto;


import java.util.List;
import java.util.Map;

public class UserProfileDTO {

    private Long userId;
    private String name;
    private String email;
    private String phone;
    private Map<String, Object> preferences;
    private List<SavedAddressDTO> savedAddresses;
    private Integer totalAddresses;

    public UserProfileDTO(Long userId, String name, String email, String phone,
                          Map<String, Object> preferences,
                          List<SavedAddressDTO> savedAddresses,
                          Integer totalAddresses) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.phone = phone;
        this.preferences = preferences;
        this.savedAddresses = savedAddresses;
        this.totalAddresses = totalAddresses;
    }

    public Long getUserId() { return userId; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPhone() { return phone; }
    public Map<String, Object> getPreferences() { return preferences; }
    public List<SavedAddressDTO> getSavedAddresses() { return savedAddresses; }
    public Integer getTotalAddresses() { return totalAddresses; }
}
