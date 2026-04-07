package org.project.service;

import java.util.Optional;
import org.project.model.User;
import org.project.repository.UserRepository;
import org.springframework.stereotype.Service;

@Service
public class UserService {

    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    public Optional<User> register(String name, String email, String password) {
        return userRepository.register(name, email, password);
    }

    public Optional<User> authenticate(String email, String password) {
        return userRepository.authenticate(email, password);
    }
}
