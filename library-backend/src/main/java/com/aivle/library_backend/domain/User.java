package com.aivle.library_backend.domain;


import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "users")
@EntityListeners(AuditingEntityListener.class)
@Getter
@NoArgsConstructor
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String email;

    @Column(nullable = false)
    private String password;

    @Column(nullable = false, length = 50)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Role role;

    @CreatedDate
    @Column(updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    private LocalDateTime updatedAt;

    private LocalDateTime deletedAt;

    @Builder
    public User(String email, String password, String name, Role role){
        this.email = email;
        this.password = password;
        this.name = name;
        this.role = (role != null) ? role : Role.USER;
        this.deletedAt = null;
    }

    public void changeName(String name){
        this.name = name;
    }

    public void changeEmail(String email){
        this.email = email;
    }

    public void changePassword(String encodedPassword) { this.password = encodedPassword; }

    public void withdraw(String randomEncodePassword){
        this.email = "deleted_" + this.id + "@withdrawn.local";
        this.name = "탈퇴한 회원";
        this.password = randomEncodePassword;
        this.deletedAt = LocalDateTime.now();
    }

    public boolean isDeleted(){
        return deletedAt != null;
    }
}
