package com.aivle.library_backend.controller;

import com.aivle.library_backend.dto.user.LoginRequest;
import com.aivle.library_backend.dto.user.SignupRequest;
import com.aivle.library_backend.dto.user.UserResponse;
import com.aivle.library_backend.dto.user.UserUpdateRequest;
import com.aivle.library_backend.service.UserService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    @GetMapping("/users/{id}")
    public UserResponse getUser(@PathVariable Long id){
        return userService.getById(id);
    }

    @PostMapping("/auth/signup")
    public UserResponse signupUser(@RequestBody SignupRequest request){
        return userService.signup(request);
    }

    @PatchMapping("/users/{id}")
    public UserResponse updateUser(@PathVariable Long id, @RequestBody UserUpdateRequest request){
        return userService.update(id, request);
    }

    @DeleteMapping("/users/{id}")
    public void deleteUser(@PathVariable Long id){
        userService.delete(id);
    }

    @PostMapping("/auth/login")
    public UserResponse login(@RequestBody @Valid LoginRequest request){
        return userService.login(request);
    }
}
