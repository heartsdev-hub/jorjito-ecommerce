package com.cibermax.ecommerce.shared.storage;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.ImageIO;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Component
@EnableConfigurationProperties(ProfilePhotoStorageProperties.class)
public class ProfilePhotoStorage {

    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("jpg", "jpeg", "png");

    private final ProfilePhotoStorageProperties properties;

    public ProfilePhotoStorage(ProfilePhotoStorageProperties properties) {
        this.properties = properties;
    }

    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return null;
        }
        if (file.getSize() > properties.maxFileSize().toBytes()) {
            throw new StorageException("La fotografía supera el tamaño máximo permitido");
        }

        String extension = extensionOf(file.getOriginalFilename());
        if (!ALLOWED_EXTENSIONS.contains(extension)) {
            throw new StorageException("La fotografía debe ser JPG, JPEG o PNG");
        }

        try (InputStream inputStream = file.getInputStream()) {
            if (ImageIO.read(inputStream) == null) {
                throw new StorageException("El contenido del archivo no es una imagen válida");
            }
        } catch (IOException exception) {
            throw new StorageException("No se pudo leer la fotografía", exception);
        }

        Path root = rootPath();
        Path target = root.resolve(UUID.randomUUID() + "." + extension).normalize();
        if (!target.startsWith(root)) {
            throw new StorageException("La ruta de la fotografía no es válida");
        }

        try {
            Files.createDirectories(root);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, target);
            }
            return root.relativize(target).toString().replace('\\', '/');
        } catch (IOException exception) {
            throw new StorageException("No se pudo almacenar la fotografía", exception);
        }
    }

    public void delete(String relativePath) {
        if (!StringUtils.hasText(relativePath)) {
            return;
        }
        Path root = rootPath();
        Path target = root.resolve(relativePath).normalize();
        if (!target.startsWith(root)) {
            throw new StorageException("La ruta de la fotografía no es válida");
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException exception) {
            throw new StorageException("No se pudo eliminar la fotografía anterior", exception);
        }
    }

    private Path rootPath() {
        return Path.of(properties.directory()).toAbsolutePath().normalize();
    }

    private String extensionOf(String originalFilename) {
        if (!StringUtils.hasText(originalFilename)) {
            throw new StorageException("La fotografía debe tener una extensión válida");
        }
        String cleanName = originalFilename.replace('\\', '/');
        int lastSlash = cleanName.lastIndexOf('/');
        if (lastSlash >= 0) {
            cleanName = cleanName.substring(lastSlash + 1);
        }
        if (cleanName.chars().anyMatch(Character::isISOControl)) {
            throw new StorageException("El nombre de la fotografía contiene caracteres no válidos");
        }
        int separator = cleanName.lastIndexOf('.');
        if (separator < 0 || separator == cleanName.length() - 1) {
            throw new StorageException("La fotografía debe tener una extensión válida");
        }
        return cleanName.substring(separator + 1).toLowerCase(Locale.ROOT);
    }
}
