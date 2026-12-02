package com.cibermax.ecommerce.shared.storage;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.util.unit.DataSize;

@ConfigurationProperties(prefix = "storage.profile")
public record ProfilePhotoStorageProperties(
        String directory,
        DataSize maxFileSize
) {

    public ProfilePhotoStorageProperties {
        directory = directory == null || directory.isBlank() ? "uploads/profile" : directory;
        maxFileSize = maxFileSize == null ? DataSize.ofMegabytes(5) : maxFileSize;
    }
}
