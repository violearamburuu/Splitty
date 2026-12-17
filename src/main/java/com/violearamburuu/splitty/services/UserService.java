package com.violearamburuu.splitty.services;

import com.violearamburuu.splitty.exception.ConflictException;
import com.violearamburuu.splitty.exception.NotFoundException;
import com.violearamburuu.splitty.model.*;
import com.violearamburuu.splitty.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.Locale;

@Service
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder){
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    public User createUser(String name, String email, String password){
        if (userRepository.findByEmail(normalizeEmail(email)).isPresent()){
            throw new ConflictException("Email already in use: " + email);
        }
        String hashedPassword = passwordEncoder.encode(password);
        User user = new User(name, normalizeEmail(email), hashedPassword);
        userRepository.save(user);
        return user;
    }

    public void deleteUser(User user){
        if (userRepository.findByEmail(user.getEmail()).isPresent()){
            userRepository.delete(user);
        }
    }

    public User findUserByEmail(String email){
        return userRepository.findByEmail(normalizeEmail(email)).orElseThrow(() -> new NotFoundException("User not found: " + email));
    }

    public User findUserById(long id){
        return userRepository.findById(id).orElseThrow(() -> new NotFoundException("User not found"));
    }

    private String normalizeEmail(String email) {
        return email.toLowerCase(Locale.ROOT);
    }
}
