package com.cibermax.ecommerce.shared.storage;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.MediaTypeFactory;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.file.Files;
import java.nio.file.Path;

@Controller
public class ProfilePhotoController {

    private final ProfilePhotoStorageProperties properties;

    public ProfilePhotoController(ProfilePhotoStorageProperties properties) {
        this.properties = properties;
    }

    @GetMapping("/uploads/profile/{filename:.+}")
    public ResponseEntity<Resource> getPhoto(@PathVariable String filename) {
        Path root = Path.of(properties.directory()).toAbsolutePath().normalize();
        Path target = root.resolve(filename).normalize();

        if (!target.startsWith(root) || !Files.isRegularFile(target)) {
            return ResponseEntity.notFound().build();
        }

        Resource resource = new FileSystemResource(target);
        MediaType mediaType = MediaTypeFactory.getMediaType(resource)
                .orElse(MediaType.APPLICATION_OCTET_STREAM);
        return ResponseEntity.ok()
                .contentType(mediaType)
                .body(resource);
    }
}
