package com.sparta.payment_system.service;

import com.sparta.payment_system.dto.request.UserCreateRequest;
import com.sparta.payment_system.dto.request.UserUpdateRequest;
import com.sparta.payment_system.dto.response.UserResponse;
import com.sparta.payment_system.entity.User;
import com.sparta.payment_system.exception.ResourceNotFoundException;
import com.sparta.payment_system.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
@DisplayName("UserService 테스트")
class UserServiceTest {

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    private User testUser;
    private UserCreateRequest createRequest;

    @BeforeEach
    void setUp() {
        testUser = new User();
        testUser.setUserId(1L);
        testUser.setName("홍길동");
        testUser.setEmail("hong@example.com");
        testUser.setPhone("010-1234-5678");
        testUser.setAddress("서울시 강남구");

        createRequest = new UserCreateRequest(
                "홍길동",
                "hong@example.com",
                "010-1234-5678",
                "서울시 강남구"
        );
    }

    @Test
    @DisplayName("사용자 생성 - 성공")
    void createUser_Success() {
        // given
        given(userRepository.save(any(User.class))).willReturn(testUser);

        // when
        UserResponse response = userService.createUser(createRequest);

        // then
        assertThat(response).isNotNull();
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("홍길동");
        assertThat(response.getEmail()).isEqualTo("hong@example.com");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("사용자 ID로 조회 - 성공")
    void getUserById_Success() {
        // given
        given(userRepository.findById(1L)).willReturn(Optional.of(testUser));

        // when
        UserResponse response = userService.getUserById(1L);

        // then
        assertThat(response).isNotNull();
        assertThat(response.getUserId()).isEqualTo(1L);
        assertThat(response.getName()).isEqualTo("홍길동");
    }

    @Test
    @DisplayName("사용자 ID로 조회 - 존재하지 않는 사용자")
    void getUserById_NotFound() {
        // given
        given(userRepository.findById(999L)).willReturn(Optional.empty());

        // when & then
        assertThatThrownBy(() -> userService.getUserById(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }

    @Test
    @DisplayName("사용자 이메일로 조회 - 성공")
    void getUserByEmail_Success() {
        // given
        given(userRepository.findByEmail("hong@example.com")).willReturn(Optional.of(testUser));

        // when
        UserResponse response = userService.getUserByEmail("hong@example.com");

        // then
        assertThat(response).isNotNull();
        assertThat(response.getEmail()).isEqualTo("hong@example.com");
    }

    @Test
    @DisplayName("사용자 정보 수정 - 성공")
    void updateUser_Success() {
        // given
        UserUpdateRequest updateRequest = new UserUpdateRequest(
                "김철수",
                "kim@example.com",
                "010-9876-5432",
                "부산시 해운대구"
        );

        testUser.setName("김철수");
        testUser.setEmail("kim@example.com");
        testUser.setPhone("010-9876-5432");
        testUser.setAddress("부산시 해운대구");

        given(userRepository.findById(1L)).willReturn(Optional.of(testUser));
        given(userRepository.save(any(User.class))).willReturn(testUser);

        // when
        UserResponse response = userService.updateUser(1L, updateRequest);

        // then
        assertThat(response.getName()).isEqualTo("김철수");
        assertThat(response.getEmail()).isEqualTo("kim@example.com");
        verify(userRepository).save(any(User.class));
    }

    @Test
    @DisplayName("모든 사용자 조회 - 성공")
    void getAllUsers_Success() {
        // given
        User user2 = new User();
        user2.setUserId(2L);
        user2.setName("김철수");
        user2.setEmail("kim@example.com");

        given(userRepository.findAll()).willReturn(List.of(testUser, user2));

        // when
        List<UserResponse> responses = userService.getAllUsers();

        // then
        assertThat(responses).hasSize(2);
        assertThat(responses.get(0).getName()).isEqualTo("홍길동");
        assertThat(responses.get(1).getName()).isEqualTo("김철수");
    }

    @Test
    @DisplayName("사용자 삭제 - 성공")
    void deleteUser_Success() {
        // given
        given(userRepository.existsById(1L)).willReturn(true);

        // when
        userService.deleteUser(1L);

        // then
        verify(userRepository).deleteById(1L);
    }

    @Test
    @DisplayName("사용자 삭제 - 존재하지 않는 사용자")
    void deleteUser_NotFound() {
        // given
        given(userRepository.existsById(999L)).willReturn(false);

        // when & then
        assertThatThrownBy(() -> userService.deleteUser(999L))
                .isInstanceOf(ResourceNotFoundException.class);
    }
}
