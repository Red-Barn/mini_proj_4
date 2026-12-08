package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.dto.user.LoginRequest;
import com.aivle.library_backend.dto.user.SignupRequest;
import com.aivle.library_backend.dto.user.UserResponse;
import com.aivle.library_backend.dto.user.UserUpdateRequest;
import com.aivle.library_backend.exception.CustomException;
import com.aivle.library_backend.exception.ErrorCode;
import com.aivle.library_backend.repository.FavoriteRepository;
import com.aivle.library_backend.repository.RentalRepository;
import com.aivle.library_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import com.aivle.library_backend.dto.user.PasswordChangeRequest;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final RentalRepository rentalRepository;
    private final FavoriteRepository favoriteRepository;
    private final PasswordEncoder passwordEncoder;

    // 내부용 -> 비밀번호까지 다 나옴
    private User findById(Long id){
        return userRepository.findById(id)
                .filter(user -> !user.isDeleted())
                .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));
    }

    // 외부용 -> 비밀번호 제거된 DTO 사용
    @Transactional(readOnly = true)
    public UserResponse getById(Long id){
        return UserResponse.from(findById(id));
    }

    @Transactional
    public UserResponse signup(SignupRequest request){
        String email = request.getEmail();
        String password = request.getPassword();

        if(userRepository.existsByEmail(email)){
            throw new CustomException(ErrorCode.EMAIL_DUPLICATED);
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(password))
                .name(request.getName())
                .role(Role.USER)
                .build();

        return UserResponse.from(userRepository.save(user));
    }

    @Transactional
    public UserResponse update(Long id, UserUpdateRequest request){
        User existing = findById(id);
        String newEmail = request.getEmail();

        if(request.getName() != null){
            existing.changeName(request.getName());
        }

        if(request.getEmail() != null && !newEmail.equals(existing.getEmail())){
            if(userRepository.existsByEmail(newEmail)){
                throw new CustomException(ErrorCode.EMAIL_DUPLICATED);
            }
            existing.changeEmail(request.getEmail());
        }

        return UserResponse.from(userRepository.save(existing));
    }

    @Transactional
    public void delete(Long id){
        User user = findById(id);

        if(rentalRepository.countByUserIdAndReturnedAtIsNull(id) > 0){
            throw new CustomException(ErrorCode.USER_HAS_ACTIVE_RENTALS);
        }

        favoriteRepository.deleteByUserId(id);

        user.withdraw(passwordEncoder.encode(UUID.randomUUID().toString()));
    }

    @Transactional(readOnly = true)
    public UserResponse login(LoginRequest request){
        String email = request.getEmail();
        String password = request.getPassword();

        User user = userRepository.findByEmail(email)
                .filter(u -> !u.isDeleted())
                .orElseThrow(() -> new CustomException(ErrorCode.LOGIN_FAILED));

        if(!passwordEncoder.matches(password, user.getPassword())){
            throw new CustomException(ErrorCode.LOGIN_FAILED);
        }

        return UserResponse.from(user);
    }

    @Transactional
    public void changePassword(Long id, PasswordChangeRequest request) {
        User user = findById(id);

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw new CustomException(ErrorCode.PASSWORD_MISMATCH);
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPassword())) {
            throw new CustomException(ErrorCode.PASSWORD_SAME_AS_OLD);
        }

        user.changePassword(passwordEncoder.encode(request.getNewPassword()));
    }
}
