package com.aivle.library_backend.exception;

public class UserNotFoundException extends RuntimeException {
    public UserNotFoundException(Long id) {
        super("User not found(ID) : " + id);
    }

    public UserNotFoundException(String email){
        super("User not found(Email) : " + email);
    }
}
