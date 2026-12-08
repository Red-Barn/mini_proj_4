package com.aivle.library_backend.exception;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 실제 HTTP 응답이 { status, code, message } 형식으로 내려가는지 확인한다.
 * (컨트롤러·서비스 예외 + Spring Security가 막는 401/403 포함)
 */
@SpringBootTest
@AutoConfigureMockMvc
class ErrorResponseIntegrationTest {

    @Autowired
    MockMvc mvc;

    private void expectError(ResultActions result, int httpStatus, ErrorCode code) throws Exception {
        result.andExpect(status().is(httpStatus))
                .andExpect(jsonPath("$.status").value(httpStatus))
                .andExpect(jsonPath("$.code").value(code.name()))
                .andExpect(jsonPath("$.message").isNotEmpty());
    }

    @Test
    void missingBookReturnsBookNotFound() throws Exception {
        expectError(mvc.perform(get("/books/99999")), 404, ErrorCode.BOOK_NOT_FOUND);
    }

    @Test
    void wrongPathTypeReturnsInvalidParameter() throws Exception {
        expectError(mvc.perform(get("/books/abc")), 400, ErrorCode.INVALID_PARAMETER);
    }

    @Test
    void brokenJsonReturnsInvalidJson() throws Exception {
        expectError(mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{broken")),
                400, ErrorCode.INVALID_JSON);
    }

    @Test
    void validationFailureReturnsFieldMessage() throws Exception {
        mvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"not-email\",\"password\":\"12345678\",\"name\":\"테스트\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value(ErrorCode.INVALID_INPUT.name()))
                .andExpect(jsonPath("$.message").value("이메일 형식이 아닙니다."));
    }

    @Test
    void wrongPasswordReturnsLoginFailed() throws Exception {
        expectError(mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"nobody@example.com\",\"password\":\"wrongpass\"}")),
                401, ErrorCode.LOGIN_FAILED);
    }

    @Test
    void notLoggedInReturnsUnauthorizedJson() throws Exception {
        expectError(mvc.perform(post("/books/1/likes")), 401, ErrorCode.UNAUTHORIZED);
        expectError(mvc.perform(get("/users/me")), 401, ErrorCode.UNAUTHORIZED);
    }

    @Test
    void userOnAdminPageReturnsForbiddenJson() throws Exception {
        MockHttpSession session = signupAndLogin("forbidden-test@example.com");
        expectError(mvc.perform(get("/admin/summary").session(session)), 403, ErrorCode.FORBIDDEN);
    }

    @Test
    void duplicateSignupReturnsEmailDuplicated() throws Exception {
        String body = "{\"email\":\"dup-test@example.com\",\"password\":\"12345678\",\"name\":\"테스트\"}";
        mvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        expectError(mvc.perform(post("/auth/signup").contentType(MediaType.APPLICATION_JSON).content(body)),
                409, ErrorCode.EMAIL_DUPLICATED);
    }

    private MockHttpSession signupAndLogin(String email) throws Exception {
        mvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"12345678\",\"name\":\"테스트\"}"))
                .andExpect(status().isCreated());

        return (MockHttpSession) mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"12345678\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }
}
