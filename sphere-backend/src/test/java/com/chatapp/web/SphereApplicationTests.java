package com.chatapp.web;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(useMainMethod = SpringBootTest.UseMainMethod.ALWAYS)
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SphereApplicationTests {
    @TempDir
    private static Path temporaryStorage;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @DynamicPropertySource
    static void configureMediaStorage(DynamicPropertyRegistry registry) {
        registry.add("SPHERE_MEDIA_ROOT", () -> mediaRoot().toString());
    }

    private static Path mediaRoot() {
        return temporaryStorage.resolve("media files #test");
    }

    @Test
    void publicRoutesDoNotRequireAuthentication() throws Exception {
        mvc.perform(post("/login")).andExpect(status().isBadRequest());
        mvc.perform(get("/uploadMediaFiles/missing-test-file.png")).andExpect(status().isNotFound());
        mvc.perform(get("/uploadProfilePic/missing-test-file.png")).andExpect(status().isNotFound());
    }

    @Test
    void privateRoutesRequireAuthentication() throws Exception {
        mvc.perform(get("/profile/1")).andExpect(status().isUnauthorized());
        mvc.perform(post("/uploadMediaFiles")).andExpect(status().isUnauthorized());
    }

    @Test
    @Transactional
    void signupAndLoginIssueATokenForProtectedRequests() throws Exception {
        signupToken();
        var login = mvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"coverage-user","password":"test-password"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("coverage-user"))
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();

        var authorization = "Bearer " + json.readTree(login.getResponse().getContentAsString()).get("token").asText();
        mvc.perform(get("/api/chatbot/messages").header(HttpHeaders.AUTHORIZATION, authorization))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.messages").isEmpty())
                .andExpect(jsonPath("$.hasMore").value(false))
                .andExpect(jsonPath("$.configured").value(false));
        mvc.perform(post("/api/chatbot/messages")
                        .header(HttpHeaders.AUTHORIZATION, authorization)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"content\":\"Hi\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("Enter a message between 1 and 4000 characters and a request ID."));
    }

    @ParameterizedTest
    @CsvSource({"/uploadMediaFiles,chatMediaUploads", "/uploadProfilePic,usersProfilePic"})
    @Transactional
    void createsMediaDirectoryOnFirstUploadAndServesTheSavedFile(String endpoint, String folder) throws Exception {
        var directory = mediaRoot().resolve(folder);
        assertThat(directory).doesNotExist();
        byte[] bytes = {1, 2, 3};
        var upload = new MockMultipartFile("file", "example.png", "image/png", bytes);

        var result = mvc.perform(multipart(endpoint).file(upload)
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + signupToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.url").isNotEmpty())
                .andReturn();

        var url = json.readTree(result.getResponse().getContentAsString()).get("url").asText();
        assertThat(url).startsWith(endpoint + "/");
        assertThat(Files.readAllBytes(directory.resolve(url.substring(endpoint.length() + 1)))).containsExactly(bytes);
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(content().bytes(bytes));
    }

    private String signupToken() throws Exception {
        var signup = mvc.perform(post("/signup").contentType(MediaType.APPLICATION_JSON).content("""
                        {"username":"coverage-user","email":"coverage@example.com","password":"test-password"}
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        return json.readTree(signup.getResponse().getContentAsString()).get("token").asText();
    }

    @Test
    void corsPreflightAllowsTheConfiguredFrontendOrigin() throws Exception {
        mvc.perform(options("/profile/1")
                        .header(HttpHeaders.ORIGIN, "http://localhost:5173")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET")
                        .header(HttpHeaders.ACCESS_CONTROL_REQUEST_HEADERS, "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:5173"))
                .andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_CREDENTIALS, "true"));
    }
}
