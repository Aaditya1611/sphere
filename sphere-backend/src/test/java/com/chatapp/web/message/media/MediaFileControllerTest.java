package com.chatapp.web.message.media;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Files;
import java.nio.file.Path;

import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class MediaFileControllerTest {
    @TempDir
    private Path storage;

    @ParameterizedTest
    @CsvSource({"/uploadMediaFiles,chatMediaUploads", "/uploadProfilePic,usersProfilePic"})
    void savesBytesAndReturnsADistinctUrlForEveryUpload(String endpoint, String folder) throws Exception {
        var mvc = MockMvcBuilders.standaloneSetup(new MediaFileController(new MediaStorage(storage.toString())))
                .build();
        byte[] bytes = {1, 2, 3};
        var file = new MockMultipartFile("file", "example.png", "image/png", bytes);

        var first = mvc.perform(multipart(endpoint).file(file)).andExpect(status().isOk()).andReturn();
        var second = mvc.perform(multipart(endpoint).file(file)).andExpect(status().isOk()).andReturn();
        var json = new ObjectMapper();
        var firstUrl = json.readTree(first.getResponse().getContentAsString()).path("url").asText();
        var secondUrl = json.readTree(second.getResponse().getContentAsString()).path("url").asText();

        assertThat(firstUrl).startsWith(endpoint + "/").endsWith("_example.png").isNotEqualTo(secondUrl);
        assertThat(secondUrl).startsWith(endpoint + "/").endsWith("_example.png");
        assertThat(Files.readAllBytes(storage.resolve(folder).resolve(firstUrl.substring(endpoint.length() + 1))))
                .containsExactly(bytes);
        assertThat(Files.readAllBytes(storage.resolve(folder).resolve(secondUrl.substring(endpoint.length() + 1))))
                .containsExactly(bytes);
    }

    @ParameterizedTest
    @CsvSource({"/uploadMediaFiles,File upload failed", "/uploadProfilePic,Profile pic upload failed"})
    void reportsStorageFailure(String endpoint, String error) throws Exception {
        var unavailable = Files.createFile(storage.resolve("destination-is-a-file"));
        var mvc = MockMvcBuilders.standaloneSetup(new MediaFileController(new MediaStorage(unavailable.toString())))
                .build();

        mvc.perform(multipart(endpoint).file("file", new byte[] {1}))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string(error));
    }
}
