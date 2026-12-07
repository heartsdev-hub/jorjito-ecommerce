package com.cibermax.ecommerce.modules.marca.integration;

import com.cibermax.ecommerce.config.TestContainersConfig;
import com.cibermax.ecommerce.modules.marca.entity.Marca;
import com.cibermax.ecommerce.modules.marca.repository.MarcaRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestContainersConfig.class)
@WithMockUser(username = "marca-integration-user", authorities = {"MARCA_CREAR", "MARCA_LISTAR", "MARCA_ACTUALIZAR"})
class MarcaIntegrationTest {

    private static final String API_URL = "/api/v1/marcas";
    private static final String LIST_CACHE = "marcas:list:v1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private MarcaRepository marcaRepository;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void prepareDatabase() {
        clearCache();
        marcaRepository.deleteAll();
        marcaRepository.flush();
    }

    @AfterEach
    void cleanDatabase() {
        clearCache();
        marcaRepository.deleteAll();
        marcaRepository.flush();
        clearCache();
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
                .andExpect(redirectedUrl("/marcas"));

        assertThat(marcaRepository.existsByNombreIgnoreCase("Kingston")).isTrue();
    }

    @Test
    void findAll_returnsPersistedBrandsOrderedByName() throws Exception {
        marcaRepository.saveAndFlush(new Marca(null, "Logitech", null, null));
        marcaRepository.saveAndFlush(new Marca(null, "Kingston", null, null));

        mockMvc.perform(get(API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].nombre").value("Kingston"))
                .andExpect(jsonPath("$.data[1].nombre").value("Logitech"));
    }

    @Test
    void findAll_returnsEmptyListWhenThereAreNoBrands() throws Exception {
        mockMvc.perform(get(API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void findAll_usesRedisCache() throws Exception {
        marcaRepository.saveAndFlush(new Marca(null, "Logitech", null, null));

        mockMvc.perform(get(API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombre").value("Logitech"));

        marcaRepository.deleteAll();
        marcaRepository.flush();

        mockMvc.perform(get(API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombre").value("Logitech"));

        Cache cache = cacheManager.getCache(LIST_CACHE);
        assertThat(cache).isNotNull();
        assertThat(cache.get("all")).isNotNull();
    }

    @Test
    void create_evictsListCache() throws Exception {
        marcaRepository.saveAndFlush(new Marca(null, "Logitech", null, null));
        mockMvc.perform(get(API_URL)).andExpect(status().isOk());

        mockMvc.perform(post(API_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Kingston\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get(API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    void update_persistsBrandAndEvictsListCache() throws Exception {
        Marca saved = marcaRepository.saveAndFlush(new Marca(null, "Logitech", null, null));

        mockMvc.perform(get(API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombre").value("Logitech"));

        mockMvc.perform(put(API_URL + "/" + saved.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Logitech G\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.message").value("Marca actualizada correctamente"))
                .andExpect(jsonPath("$.data.id").value(saved.getId().toString()))
                .andExpect(jsonPath("$.data.nombre").value("Logitech G"));

        Marca updated = marcaRepository.findById(saved.getId()).orElseThrow();
        assertThat(updated.getNombre()).isEqualTo("Logitech G");
        assertThat(updated.getUpdatedAt()).isNotNull();

        mockMvc.perform(get(API_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombre").value("Logitech G"));
    }

    @Test
    void update_rejectsDuplicateName() throws Exception {
        Marca first = marcaRepository.saveAndFlush(new Marca(null, "Logitech", null, null));
        marcaRepository.saveAndFlush(new Marca(null, "Kingston", null, null));

        mockMvc.perform(put(API_URL + "/" + first.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\" kingston \"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));

        assertThat(marcaRepository.findById(first.getId()).orElseThrow().getNombre())
                .isEqualTo("Logitech");
    }

    @Test
    void update_returnsNotFound() throws Exception {
        mockMvc.perform(put(API_URL + "/" + java.util.UUID.randomUUID())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Logitech G\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void update_rejectsBlankName() throws Exception {
        Marca saved = marcaRepository.saveAndFlush(new Marca(null, "Logitech", null, null));

        mockMvc.perform(put(API_URL + "/" + saved.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.nombre").value("El nombre de la marca es obligatorio"));
    }

    @Test
    void updateFromForm_persistsBrandAndRedirects() throws Exception {
        Marca saved = marcaRepository.saveAndFlush(new Marca(null, "Logitech", null, null));

        mockMvc.perform(post("/marcas/" + saved.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("nombre", "Logitech G"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/marcas"));

        assertThat(marcaRepository.findById(saved.getId()).orElseThrow().getNombre())
                .isEqualTo("Logitech G");
    }

    private void clearCache() {
        Cache cache = cacheManager.getCache(LIST_CACHE);
        if (cache != null) {
            cache.clear();
        }
    }
}
