package com.chatapp.web.message.media;

import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;


@RestController
public class MediaFileController {
    private final MediaStorage storage;

    public MediaFileController(MediaStorage storage) {
        this.storage = storage;
    }

    @PostMapping("/uploadMediaFiles")
    public ResponseEntity<?> uploadMediaFile(@RequestParam("file") MultipartFile file) {
        return upload(file, storage.chatUploads(), "/uploadMediaFiles/", "File upload failed");
    }

    @PostMapping("/uploadProfilePic")
    public ResponseEntity<?> uploadProfilePicture(@RequestParam("file") MultipartFile file) {
        return upload(file, storage.profilePictures(), "/uploadProfilePic/", "Profile pic upload failed");
    }

    private ResponseEntity<?> upload(MultipartFile file, Path directory, String urlPrefix, String failureMessage) {
        try {
            Files.createDirectories(directory);
            String fileName = UUID.randomUUID() + "_" + file.getOriginalFilename();
            Files.write(directory.resolve(fileName), file.getBytes());
            return ResponseEntity.ok(Map.of("url", urlPrefix + fileName));
        } catch (IOException e) {
            return ResponseEntity.status(500).body(failureMessage);
        }
    }
    

                                /// ***** Will use this method to download a media file later on instead of returning the media URL ***** ///

//     @GetMapping("/getMediaFiles{filename}")
//     public ResponseEntity<?> getMediaFile(@PathVariable String filename) {

//         try {

//             // Sanitize filename to prevent directory traversal attacks
//             Path filePath = Paths.get(UPLOAD_DIR).resolve(filename).normalize();

//             // Ensure the resulting path is actually inside our upload directory
//             if(!filePath.startsWith(UPLOAD_DIR)) {
//                 return ResponseEntity.badRequest().build();
//             }

//             Resource resource = new UrlResource(filePath.toUri());

//             if(resource.exists() && resource.isReadable()) {

//                 // Determine content type
//                 String contentType = Files.probeContentType(filePath);
//                 if(contentType == null) {
//                     contentType = "application/octate-stream"; // Default binary type
//                 }
//                 return ResponseEntity.ok().contentType(MediaType.parseMediaType(contentType)).body(resource);
//             }
//             else {
//                 return ResponseEntity.notFound().build();
//             }

//         }catch (Exception e) {
//             return ResponseEntity.internalServerError().build();
//         }
//    }
    
}
