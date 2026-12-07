package com.aivle.library_backend.service;

import com.aivle.library_backend.domain.Role;
import com.aivle.library_backend.domain.User;
import com.aivle.library_backend.dto.user.LoginRequest;
import com.aivle.library_backend.dto.user.SignupRequest;
import com.aivle.library_backend.dto.user.UserResponse;
import com.aivle.library_backend.dto.user.UserUpdateRequest;
import com.aivle.library_backend.exception.DuplicateEmailException;
import com.aivle.library_backend.exception.UserNotFoundException;
import com.aivle.library_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.hibernate.boot.model.naming.IllegalIdentifierException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UserService {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    // 내부용 -> 비밀번호까지 다 나옴
    private User findById(Long id){
        return userRepository.findById(id)
                .orElseThrow(() -> new UserNotFoundException(id));
    }

    private User findByEmail(String email){
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException(email));
    }

    // 외부용 -> 비밀번호 제거된 DTO 사용
    public UserResponse getById(Long id){
        return UserResponse.from(findById(id));
    }

    public UserResponse signup(SignupRequest request){
        String email = request.getEmail();
        String password = request.getPassword();

        if(userRepository.existsByEmail(email)){
            throw new DuplicateEmailException(email);
        }

        User user = User.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(password))
                .name(request.getName())
                .role(Role.USER)
                .build();

        return UserResponse.from(userRepository.save(user));
    }

    public UserResponse update(Long id, UserUpdateRequest request){
        User existing = findById(id);
        String newEmail = request.getEmail();

        if(request.getName() != null){
            existing.changeName(request.getName());
        }

        if(request.getEmail() != null && !newEmail.equals(existing.getEmail())){
            if(userRepository.existsByEmail(newEmail)){
                throw new DuplicateEmailException(newEmail);
            }
            existing.changeEmail(request.getEmail());
        }

        return UserResponse.from(userRepository.save(existing));
    }

    public void delete(Long id){
        if(!userRepository.existsById(id)){
            throw new UserNotFoundException(id);
        }
        userRepository.deleteById(id);
    }

    public UserResponse login(LoginRequest request){
        String email = request.getEmail();
        String password = request.getPassword();

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new UserNotFoundException(email));

        if(!passwordEncoder.matches(password, user.getPassword())){
            throw new IllegalArgumentException("비밀번호가 틀렸습니다.");
        }

        return UserResponse.from(user);
    }
}
