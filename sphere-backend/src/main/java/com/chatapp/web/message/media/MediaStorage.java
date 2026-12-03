package com.chatapp.web.message.media;

import java.nio.file.Path;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class MediaStorage {
    private final Path root;

    public MediaStorage(@Value("${sphere.media.root}") String root) {
        this.root = Path.of(root).toAbsolutePath().normalize();
    }

    public Path chatUploads() {
        return root.resolve("chatMediaUploads");
    }

    public Path profilePictures() {
        return root.resolve("usersProfilePic");
    }
}
