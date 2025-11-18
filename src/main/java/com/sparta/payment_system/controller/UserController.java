package com.sparta.payment_system.controller;

import com.sparta.payment_system.dto.request.UserCreateRequest;
import com.sparta.payment_system.dto.request.UserUpdateRequest;
import com.sparta.payment_system.dto.response.UserResponse;
import com.sparta.payment_system.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;

    @PostMapping("/user")
    public ResponseEntity<UserResponse> createUser(
            @RequestParam String email,
            @RequestParam String passwordHash,
            @RequestParam(required = false) String name) {
        try {
            UserCreateRequest request = new UserCreateRequest();
            request.setEmail(email);
            request.setName(name);
            // passwordHash는 보안상 UserCreateRequest에 포함되지 않을 수 있습니다.
            // TODO: 적절한 인증/인가 메커니즘 적용 필요

            UserResponse user = userService.createUser(request);
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            System.err.println("사용자 생성 중 오류 발생: " + e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        try {
            List<UserResponse> users = userService.getAllUsers();
            return ResponseEntity.ok(users);
        } catch (Exception e) {
            System.err.println("사용자 목록 조회 중 오류 발생: " + e.getMessage());
            return ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<UserResponse> getUserById(@PathVariable Long userId) {
        try {
            UserResponse user = userService.getUserById(userId);
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            System.err.println("사용자 조회 중 오류 발생: " + e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/user/email/{email}")
    public ResponseEntity<UserResponse> getUserByEmail(@PathVariable String email) {
        try {
            UserResponse user = userService.getUserByEmail(email);
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            System.err.println("이메일로 사용자 조회 중 오류 발생: " + e.getMessage());
            return ResponseEntity.notFound().build();
        }
    }

    @PutMapping("/user/{userId}")
    public ResponseEntity<UserResponse> updateUser(
            @PathVariable Long userId,
            @RequestParam(required = false) String email,
            @RequestParam(required = false) String passwordHash,
            @RequestParam(required = false) String name) {
        try {
            UserUpdateRequest request = new UserUpdateRequest();
            request.setEmail(email);
            request.setName(name);
            // passwordHash는 보안상 별도 처리 필요
            // TODO: 적절한 인증/인가 메커니즘 적용 필요

            UserResponse user = userService.updateUser(userId, request);
            return ResponseEntity.ok(user);
        } catch (Exception e) {
            System.err.println("사용자 업데이트 중 오류 발생: " + e.getMessage());
            return ResponseEntity.badRequest().build();
        }
    }

    @DeleteMapping("/user/{userId}")
    public ResponseEntity<String> deleteUser(@PathVariable Long userId) {
        try {
            userService.deleteUser(userId);
            return ResponseEntity.ok("User deleted successfully");
        } catch (Exception e) {
            System.err.println("사용자 삭제 중 오류 발생: " + e.getMessage());
            return ResponseEntity.internalServerError().body("Failed to delete user");
        }
    }
}
