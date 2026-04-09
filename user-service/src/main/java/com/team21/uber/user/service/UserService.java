package com.team21.uber.user.service;

import com.team21.uber.user.model.Role;
import com.team21.uber.user.model.User;
import com.team21.uber.user.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class UserService {
    private final UserRepository userRepository;

    public UserService(UserRepository repo) {
        userRepository = repo;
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