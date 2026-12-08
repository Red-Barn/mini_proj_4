package com.aivle.library_backend.dto.user;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class UserUpdateRequest {
    @Size(min = 1, max = 50, message = "이름은 1~50자로 입력해 주세요.")
    @Pattern(regexp = ".*\\S.*", message = "이름은 공백만으로 입력할 수 없습니다.")
    private String name;

    @Email(message = "이메일 형식이 아닙니다.")
    @Size(max = 255, message = "이메일은 255자 이내여야 합니다.")
    private String email;
}
