package org.project.repository;

import java.util.Optional;
import org.project.model.User;

public interface UserRepository {

    Optional<User> register(String name, String email, String password);

    Optional<User> authenticate(String email, String password);
}
