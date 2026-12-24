package com.example.demo;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
final class NoteControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void unauthenticatedRequestsAreRejected() throws Exception {
        mockMvc.perform(get("/api/v1/notes"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void csrfIsRequiredForCookieSessionMutations() throws Exception {
        mockMvc.perform(post("/api/v1/notes")
                        .with(user("admin"))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"title": "No CSRF", "content": "Should fail"}
                    """))
                .andExpect(status().isForbidden());
    }

    @Test
    void httpBasicAuthWorksWithoutCsrfTokenAndPageSizeIsClamped() throws Exception {
        mockMvc.perform(post("/api/v1/notes/raw")
                        .with(httpBasic("admin", "changeme"))
                        .contentType("text/markdown")
                        .content("###   \nActual Heading\nBody text"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Actual Heading"));

        mockMvc.perform(get("/api/v1/notes")
                        .with(httpBasic("admin", "changeme"))
                        .param("size", "999"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.page.size").value(100));
    }

    @Test
    void crudValidationGroupsAndOptimisticLockingLifecycle() throws Exception {
        // Create using unified NoteDTO without version -> 201 Created
        var created = mockMvc.perform(post("/api/v1/notes")
                        .with(user("admin"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"title": "Initial", "content": "# Hello **World**"}
                    """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.version").value(0))
                .andExpect(jsonPath("$.renderedHtml", containsString("<h1>Hello <strong>World</strong></h1>")))
                .andReturn();

        Long id = JsonPath.parse(created.getResponse().getContentAsString()).read("$.id", Long.class);

        // Update without version -> 400 Bad Request (enforced by NoteDTO.OnUpdate)
        mockMvc.perform(put("/api/v1/notes/{id}", id)
                        .with(user("admin"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"title": "Missing Version", "content": "Should fail"}
                    """))
                .andExpect(status().isBadRequest());

        // Valid update with version 0 -> 200 OK, version 1
        mockMvc.perform(put("/api/v1/notes/{id}", id)
                        .with(user("admin"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"id": %d, "title": "Updated", "content": "Plain body", "format": "PLAIN_TEXT", "version": 0}
                    """.formatted(id)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.version").value(1))
                .andExpect(jsonPath("$.renderedHtml").value("<pre>Plain body</pre>"));

        // Export before deleting -> 200 OK with .txt attachment
        mockMvc.perform(get("/api/v1/notes/{id}/export", id)
                        .with(user("admin")))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("Updated.txt")))
                .andExpect(content().string("Plain body"));

        // Stale version 0 -> 409 Conflict
        mockMvc.perform(put("/api/v1/notes/{id}", id)
                        .with(user("admin"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"id": %d, "title": "Stale", "content": "Conflict", "version": 0}
                    """.formatted(id)))
                .andExpect(status().isConflict());

        // Delete -> 204, subsequent GET -> 404
        mockMvc.perform(delete("/api/v1/notes/{id}", id)
                        .with(user("admin"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/v1/notes/{id}", id)
                        .with(user("admin")))
                .andExpect(status().isNotFound());

    }

    @Test
    void searchEscapesSqlWildcardsAndMatchesCaseInsensitively() throws Exception {
        mockMvc.perform(post("/api/v1/notes")
                        .with(user("admin"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"title": "Discount 100% off", "content": "Special deal"}
                    """))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/v1/notes")
                        .with(user("admin"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                    {"title": "Regular note", "content": "Discount 50 dollars"}
                    """))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/v1/notes")
                        .with(user("admin"))
                        .param("q", "100%"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].title").value("Discount 100% off"));
    }

    @Test
    void rawTextAndMultipartImportRespectFormatsAndRejectInvalidUtf8() throws Exception {
        mockMvc.perform(post("/api/v1/notes/raw")
                        .with(user("admin"))
                        .with(csrf())
                        .header("Content-Type", "text/markdown; charset=UTF-8")
                        .content("## Architecture Spec\n- Item A"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Architecture Spec"))
                .andExpect(jsonPath("$.format").value("MARKDOWN"));

        var txtFile = new MockMultipartFile(
                "file", "standup.txt", "text/plain", "Line 1\nLine 2".getBytes(StandardCharsets.UTF_8)
        );
        mockMvc.perform(multipart("/api/v1/notes/import")
                        .file(txtFile)
                        .with(user("admin"))
                        .with(csrf()))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("standup"))
                .andExpect(jsonPath("$.format").value("PLAIN_TEXT"));

        var invalidUtf8 = new MockMultipartFile(
                "file", "corrupt.txt", "text/plain", new byte[]{(byte) 0xFF, (byte) 0xFE, 0x00}
        );
        mockMvc.perform(multipart("/api/v1/notes/import")
                        .file(invalidUtf8)
                        .with(user("admin"))
                        .with(csrf()))
                .andExpect(status().isBadRequest());
    }
}
