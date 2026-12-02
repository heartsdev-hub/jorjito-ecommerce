package com.cibermax.ecommerce.shared.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties(prefix = "storage.profile")
public record ProfilePhotoStorageProperties(
        String directory,
        DataSize maxFileSize
) {

    public ProfilePhotoStorageProperties {
        if (directory == null || directory.isBlank() || containsControlCharacter(directory)) {
            directory = "uploads/profile";
        } else {
            directory = directory.trim();
        }
        maxFileSize = maxFileSize == null ? DataSize.ofMegabytes(5) : maxFileSize;
    }

    private static boolean containsControlCharacter(String value) {
        return value.chars().anyMatch(Character::isISOControl);
    }
}
