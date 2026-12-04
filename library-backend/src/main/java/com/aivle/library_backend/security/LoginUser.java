package com.aivle.library_backend.security;

import com.aivle.library_backend.domain.Role;

import java.io.Serializable;

public record LoginUser(Long id, String email, Role role) implements Serializable{
}
