package com.cibermax.ecommerce.modules.marca.integration;

import com.cibermax.ecommerce.config.TestContainersConfig;
import com.cibermax.ecommerce.modules.marca.entity.Marca;
import com.cibermax.ecommerce.modules.marca.repository.MarcaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestContainersConfig.class)
@WithMockUser(username = "marca-integration-user", authorities = "MARCA_CREAR")
class MarcaIntegrationTest {

    private static final String API_URL = "/api/v1/marcas";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MarcaRepository marcaRepository;

    @AfterEach
    void cleanDatabase() {
        marcaRepository.deleteAll();
        marcaRepository.flush();
    }

    @Test
    void create_persistsBrandInPostgres() throws Exception {
        mockMvc.perform(post(API_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Logitech\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.nombre").value("Logitech"))
                .andExpect(jsonPath("$.data.id").isNotEmpty())
                .andExpect(jsonPath("$.data.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.data.updatedAt").isNotEmpty());

        Marca saved = marcaRepository.findAll().get(0);
        assertThat(saved.getNombre()).isEqualTo("Logitech");
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    void create_trimsNameBeforePersisting() throws Exception {
        mockMvc.perform(post(API_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"  Logitech  \"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.nombre").value("Logitech"));

        assertThat(marcaRepository.findAll()).singleElement()
                .extracting(Marca::getNombre)
                .isEqualTo("Logitech");
    }

    @Test
    void create_rejectsDuplicateName() throws Exception {
        marcaRepository.saveAndFlush(new Marca(null, "Logitech", null, null));

        mockMvc.perform(post(API_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"logitech\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertThat(marcaRepository.count()).isEqualTo(1);
    }

    @Test
    void create_rejectsBlankName() throws Exception {
        mockMvc.perform(post(API_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.nombre").value("El nombre de la marca es obligatorio"));

        assertThat(marcaRepository.count()).isZero();
    }

    @Test
    void createFromForm_persistsBrandAndRedirects() throws Exception {
        mockMvc.perform(post("/marcas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("nombre", "Kingston"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/marcas/nuevo"));

        assertThat(marcaRepository.existsByNombreIgnoreCase("Kingston")).isTrue();
    }
}
