package com.sparta.payment_system.service;

import com.sparta.payment_system.dto.request.UserCreateRequest;
import com.sparta.payment_system.dto.request.UserUpdateRequest;
import com.sparta.payment_system.dto.response.UserResponse;
import com.sparta.payment_system.entity.User;
import com.sparta.payment_system.exception.ErrorCode;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;

    @Transactional
    public UserResponse createUser(UserCreateRequest request) {
        log.info("Creating user with email: {}", request.getEmail());

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPhone(request.getPhone());
        user.setAddress(request.getAddress());

        User savedUser = userRepository.save(user);
        log.info("User created with ID: {}", savedUser.getUserId());

        return UserResponse.from(savedUser);
    }

    public UserResponse getUserById(Long userId) {
        log.debug("Fetching user with ID: {}", userId);
        User user = findUserByIdOrThrow(userId);
        return UserResponse.from(user);
    }

    public List<UserResponse> getAllUsers() {
        log.debug("Fetching all users");
        return userRepository.findAll().stream()
                .map(UserResponse::from)
                .collect(Collectors.toList());
    }

    public UserResponse getUserByEmail(String email) {
        log.debug("Fetching user with email: {}", email);
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, email));
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse updateUser(Long userId, UserUpdateRequest request) {
        log.info("Updating user with ID: {}", userId);

        User user = findUserByIdOrThrow(userId);

        updateUserFields(user, request);

        User updatedUser = userRepository.save(user);
        log.info("User updated: {}", userId);

        return UserResponse.from(updatedUser);
    }

    @Transactional
    public void deleteUser(Long userId) {
        log.info("Deleting user with ID: {}", userId);

        if (!userRepository.existsById(userId)) {
            throw new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, String.valueOf(userId));
        }

        userRepository.deleteById(userId);
        log.info("User deleted: {}", userId);
    }

    private User findUserByIdOrThrow(Long userId) {
        return userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException(ErrorCode.USER_NOT_FOUND, String.valueOf(userId)));
    }

    private void updateUserFields(User user, UserUpdateRequest request) {
        if (request.getName() != null) {
            user.setName(request.getName());
        }
        if (request.getEmail() != null) {
            user.setEmail(request.getEmail());
        }
        if (request.getPhone() != null) {
            user.setPhone(request.getPhone());
        }
        if (request.getAddress() != null) {
            user.setAddress(request.getAddress());
        }
    }
}
