package com.stockmanagement.service;

import com.stockmanagement.dto.UserDto;
import com.stockmanagement.entity.Role;
import com.stockmanagement.entity.User;
import com.stockmanagement.exception.BadRequestException;
import com.stockmanagement.exception.ResourceNotFoundException;
import com.stockmanagement.repository.RoleRepository;
import com.stockmanagement.repository.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.HashSet;
import java.util.Set;

@Service
public class UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AuditLogService auditLogService;

    public Page<User> getAllUsers(@org.springframework.lang.NonNull Pageable pageable) {
        return userRepository.findAll(pageable);
    }

    public User getUserById(@org.springframework.lang.NonNull Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    @Transactional
    public User createUser(UserDto dto) {
        if (userRepository.existsByUsername(dto.getUsername())) {
            throw new BadRequestException("Username is already taken");
        }
        if (userRepository.existsByEmail(dto.getEmail())) {
            throw new BadRequestException("Email is already in use");
        }
        if (dto.getPassword() == null || dto.getPassword().trim().isEmpty()) {
            throw new BadRequestException("Password cannot be empty for new users");
        }

        User user = new User();
        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        user.setFullName(dto.getFullName());
        user.setPassword(passwordEncoder.encode(dto.getPassword()));
        user.setEnabled(dto.isEnabled());

        Set<Role> roles = new HashSet<>();
        if (dto.getRoles() != null) {
            for (String roleName : dto.getRoles()) {
                Role role = roleRepository.findByName(roleName)
                        .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
                roles.add(role);
            }
        } else {
            // Default to viewer role
            Role defaultRole = roleRepository.findByName("ROLE_VIEWER")
                    .orElseThrow(() -> new ResourceNotFoundException("Default ROLE_VIEWER not found"));
            roles.add(defaultRole);
        }
        user.setRoles(roles);

        User saved = userRepository.save(user);
        auditLogService.log("CREATE_USER", "Created new user account: " + saved.getUsername());
        return saved;
    }

    @Transactional
    public User updateUser(@org.springframework.lang.NonNull Long id, UserDto dto) {
        User user = getUserById(id);

        if (!user.getUsername().equals(dto.getUsername()) && userRepository.existsByUsername(dto.getUsername())) {
            throw new BadRequestException("Username is already taken");
        }
        if (!user.getEmail().equals(dto.getEmail()) && userRepository.existsByEmail(dto.getEmail())) {
            throw new BadRequestException("Email is already in use");
        }

        user.setUsername(dto.getUsername());
        user.setEmail(dto.getEmail());
        user.setFullName(dto.getFullName());
        user.setEnabled(dto.isEnabled());

        // Password change is optional during regular updates
        if (dto.getPassword() != null && !dto.getPassword().trim().isEmpty()) {
            user.setPassword(passwordEncoder.encode(dto.getPassword()));
        }

        if (dto.getRoles() != null) {
            Set<Role> roles = new HashSet<>();
            for (String roleName : dto.getRoles()) {
                Role role = roleRepository.findByName(roleName)
                        .orElseThrow(() -> new ResourceNotFoundException("Role not found: " + roleName));
                roles.add(role);
            }
            user.setRoles(roles);
        }

        User updated = userRepository.save(user);
        auditLogService.log("UPDATE_USER", "Updated user details for account: " + updated.getUsername());
        return updated;
    }

    @Transactional
    public void deleteUser(@org.springframework.lang.NonNull Long id) {
        User user = getUserById(id);
        // Prevent deleting admin username from admin account self
        if ("admin".equals(user.getUsername())) {
            throw new BadRequestException("The default admin user cannot be deleted");
        }
        userRepository.delete(user);
        auditLogService.log("DELETE_USER", "Deleted user account: " + user.getUsername());
    }

    @Transactional
    public void resetPassword(@org.springframework.lang.NonNull Long id, String newPassword) {
        if (newPassword == null || newPassword.trim().isEmpty()) {
            throw new BadRequestException("Password cannot be empty");
        }
        User user = getUserById(id);
        user.setPassword(passwordEncoder.encode(newPassword));
        userRepository.save(user);
        auditLogService.log("PASSWORD_RESET", "Password reset for user: " + user.getUsername());
    }
}
