package com.chatapp.web;

import java.nio.file.Path;

import org.springframework.context.annotation.Configuration;
import org.springframework.lang.NonNull;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.chatapp.web.message.media.MediaStorage;

@Configuration
public class WebConfig implements WebMvcConfigurer {
    private final MediaStorage storage;

    public WebConfig(MediaStorage storage) {
        this.storage = storage;
    }

    @Override
    public void addResourceHandlers(@NonNull ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploadMediaFiles/**")
                .addResourceLocations(directoryLocation(storage.chatUploads()));

        registry.addResourceHandler("/uploadProfilePic/**")
                .addResourceLocations(directoryLocation(storage.profilePictures()));
    }

    private String directoryLocation(Path directory) {
        String location = directory.toUri().toASCIIString();
        // A directory URI needs a trailing slash even before the first upload creates it.
        return location.endsWith("/") ? location : location + "/";
    }
}
