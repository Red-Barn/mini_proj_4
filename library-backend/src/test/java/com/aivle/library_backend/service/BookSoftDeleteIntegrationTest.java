package com.aivle.library_backend.service;

import com.aivle.library_backend.exception.ErrorCode;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 소프트 삭제된 도서는 상세·후기 조회는 되지만 대여·좋아요·후기 작성은 막히고,
 * 관리자 대시보드의 전체 도서 수에서는 빠진다.
 */
@SpringBootTest
@AutoConfigureMockMvc
class BookSoftDeleteIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void deletedBookIsVisibleButNotUsable() throws Exception {
        MockHttpSession admin = login("admin@example.com", "1234");
        MockHttpSession user = signupAndLogin("soft-delete-test@example.com");

        long totalBefore = totalBooks(admin);

        // 도서 등록 → 후기 작성 → 삭제
        MvcResult created = mvc.perform(post("/books").session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"삭제 테스트 도서\",\"author\":\"저자\",\"content\":\"내용\"}"))
                .andExpect(status().isCreated())
                .andReturn();
        long bookId = Long.parseLong(created.getResponse().getContentAsString().replaceAll(".*\"id\":(\\d+).*", "$1"));

        mvc.perform(post("/books/" + bookId + "/reviews").session(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"삭제 전에 쓴 후기\"}"))
                .andExpect(status().isCreated());

        mvc.perform(delete("/books/" + bookId).session(admin))
                .andExpect(status().isNoContent());

        // 상세 조회: 200 + deleted=true, 대여 불가
        mvc.perform(get("/books/" + bookId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.deleted").value(true))
                .andExpect(jsonPath("$.rentable").value(false))
                .andExpect(jsonPath("$.title").value("삭제 테스트 도서"));

        // 후기는 그대로 보임
        mvc.perform(get("/books/" + bookId + "/reviews"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].content").value("삭제 전에 쓴 후기"));

        // 대여·좋아요·새 후기는 막힘
        mvc.perform(post("/books/" + bookId + "/rentals").session(user))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(ErrorCode.BOOK_NOT_FOUND.name()));
        mvc.perform(post("/books/" + bookId + "/likes").session(user))
                .andExpect(status().isNotFound());
        mvc.perform(post("/books/" + bookId + "/reviews").session(user)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"삭제 후 후기\"}"))
                .andExpect(status().isNotFound());

        // 관리자 대시보드 전체 도서 수: 등록 후 삭제했으므로 처음과 같아야 함
        mvc.perform(get("/admin/summary").session(admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalBooks").value(totalBefore));

        // 목록에는 나오지 않음
        mvc.perform(get("/books").param("keyword", "삭제 테스트 도서"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(0));
    }

    @Test
    void likesSortPutsMostLikedFirst() throws Exception {
        MockHttpSession admin = login("admin@example.com", "1234");
        MockHttpSession user = signupAndLogin("likes-sort-test@example.com");

        // 고유한 제목으로 2권 등록 (검색 결과를 이 2권으로 한정해 응답을 작게 유지)
        long first = createBook(admin, "좋아요정렬테스트 A");
        long second = createBook(admin, "좋아요정렬테스트 B");

        // 먼저 등록한 A에만 좋아요 → 최신순이면 B가 먼저지만 좋아요순이면 A가 먼저
        mvc.perform(post("/books/" + first + "/likes").session(user))
                .andExpect(status().isCreated());

        mvc.perform(get("/books").param("sort", "likes").param("keyword", "좋아요정렬테스트"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(first))
                .andExpect(jsonPath("$.content[0].likeCount").value(1))
                .andExpect(jsonPath("$.content[1].id").value(second));
    }

    private long createBook(MockHttpSession admin, String title) throws Exception {
        String body = mvc.perform(post("/books").session(admin)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"" + title + "\",\"author\":\"저자\",\"content\":\"" + title + " 내용\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"id\":(\\d+).*", "$1"));
    }

    private long totalBooks(MockHttpSession admin) throws Exception {
        String body = mvc.perform(get("/admin/summary").session(admin))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        return Long.parseLong(body.replaceAll(".*\"totalBooks\":(\\d+).*", "$1"));
    }

    private MockHttpSession signupAndLogin(String email) throws Exception {
        mvc.perform(post("/auth/signup")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"12345678\",\"name\":\"테스트\"}"))
                .andExpect(status().isCreated());
        return login(email, "12345678");
    }

    private MockHttpSession login(String email, String password) throws Exception {
        return (MockHttpSession) mvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}"))
                .andExpect(status().isOk())
                .andReturn().getRequest().getSession(false);
    }
}
