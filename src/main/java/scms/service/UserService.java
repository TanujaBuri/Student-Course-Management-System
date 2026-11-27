package scms.service;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import scms.dto.UserRequestDTO;
import scms.entity.Role;
import scms.entity.User;
import scms.exception.DuplicateResourceException;
import scms.exception.ResourceNotFoundException;
import scms.repository.UserRepository;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final CurrentUserService currentUserService;

    public UserService(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            CurrentUserService currentUserService) {

        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.currentUserService = currentUserService;
    }

    // Create a new user account (public registration)
    public User createUser(UserRequestDTO request) {

        String normalizedEmail = request.getEmail().trim().toLowerCase();

        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateResourceException(
                    "Email already registered: " + normalizedEmail);
        }

        String hashedPassword =
                passwordEncoder.encode(request.getPassword());

        User user = new User(
                normalizedEmail,
                hashedPassword,
                Role.STUDENT
        );

        return userRepository.save(user);
    }

    // Find a user by their ID (owner or ADMIN only)
    public User findUserById(Long id) {
        currentUserService.verifyOwnerOrAdmin(id);

        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "User not found with ID: " + id));
    }
}