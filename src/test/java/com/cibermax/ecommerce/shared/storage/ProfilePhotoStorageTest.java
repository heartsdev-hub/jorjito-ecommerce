package com.cibermax.ecommerce.shared.storage;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.util.unit.DataSize;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProfilePhotoStorageTest {

    @TempDir
    Path tempDirectory;

    @Test
    void store_validatesAndStoresImageWithGeneratedName() throws Exception {
        ProfilePhotoStorage storage = new ProfilePhotoStorage(new ProfilePhotoStorageProperties(
                tempDirectory.toString(), DataSize.ofMegabytes(1)
        ));
        MockMultipartFile file = new MockMultipartFile(
                "fotoPerfil", "perfil.png", "image/png", imageBytes()
        );

        String relativePath = storage.store(file);

        assertThat(relativePath).endsWith(".png");
        assertThat(Files.exists(tempDirectory.resolve(relativePath))).isTrue();
        storage.delete(relativePath);
        assertThat(Files.exists(tempDirectory.resolve(relativePath))).isFalse();
    }

    @Test
    void store_rejectsFakeImageAndUnsupportedExtension() {
        ProfilePhotoStorage storage = new ProfilePhotoStorage(new ProfilePhotoStorageProperties(
                tempDirectory.toString(), DataSize.ofMegabytes(1)
        ));
        MockMultipartFile file = new MockMultipartFile(
                "fotoPerfil", "perfil.exe", "application/octet-stream", "not-an-image".getBytes()
        );

        assertThatThrownBy(() -> storage.store(file))
                .isInstanceOf(StorageException.class);
    }

    @Test
    void store_rejectsControlCharactersWithoutThrowingInvalidPathException() throws Exception {
        ProfilePhotoStorage storage = new ProfilePhotoStorage(new ProfilePhotoStorageProperties(
                tempDirectory.toString(), DataSize.ofMegabytes(1)
        ));
        MockMultipartFile file = new MockMultipartFile(
                "fotoPerfil", "perfil\u0013.png", "image/png", imageBytes()
        );

        assertThatThrownBy(() -> storage.store(file))
                .isInstanceOf(StorageException.class)
                .hasMessage("El nombre de la fotografía contiene caracteres no válidos");
    }

    private byte[] imageBytes() throws Exception {
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(image, "png", output);
        return output.toByteArray();
    }
}
