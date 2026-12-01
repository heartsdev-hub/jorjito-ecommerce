package com.cibermax.ecommerce.modules.subclase.integration;

import com.cibermax.ecommerce.config.TestContainersConfig;
import com.cibermax.ecommerce.modules.categoria.entity.Categoria;
import com.cibermax.ecommerce.modules.categoria.repository.CategoriaRepository;
import com.cibermax.ecommerce.modules.clasess.entity.Clasess;
import com.cibermax.ecommerce.modules.clasess.repository.ClasessRepository;
import com.cibermax.ecommerce.modules.subclase.entity.Subclase;
import com.cibermax.ecommerce.modules.subclase.repository.SubclaseRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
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

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestContainersConfig.class)
@WithMockUser(username = "subclase-integration-user", roles = "USER")
class SubclaseIntegrationTest {

    private static final String BASE_URL = "/api/v1/subclases";
    private static final String LIST_CACHE = "subclases:list:v1";
    private static final String DETAIL_CACHE = "subclases:id:v1";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private ClasessRepository clasessRepository;

    @Autowired
    private SubclaseRepository subclaseRepository;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        clearCaches();
        subclaseRepository.deleteAll();
        subclaseRepository.flush();
        clasessRepository.deleteAll();
        clasessRepository.flush();
        categoriaRepository.deleteAll();
        categoriaRepository.flush();
        clearCaches();
    }

    @Test
    @DisplayName("POST registra una subclase con código basado en la Clasess")
    void create_persistsSubclaseAndHierarchy() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");

        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Inalámbricos\",\"clasessId\":\"" + clasess.getId() + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.codigo").value("101010"))
                .andExpect(jsonPath("$.data.nombre").value("Inalámbricos"))
                .andExpect(jsonPath("$.data.categoria").value("Audio"))
                .andExpect(jsonPath("$.data.clase").value("Audífonos"))
                .andExpect(jsonPath("$.data.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.data.updatedAt").isNotEmpty());

        Subclase saved = subclaseRepository.findAll().get(0);
        assertThat(saved.getCodigo()).isEqualTo("101010");
        assertThat(saved.getClasess().getId()).isEqualTo(clasess.getId());
        assertThat(saved.getCreatedAt()).isNotNull();
        assertThat(saved.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("POST incrementa el código de subclase dentro de la misma Clasess")
    void create_incrementsCodeForSameClass() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1020");
        subclaseRepository.saveAndFlush(
                new Subclase(null, "102010", "Bluetooth", clasess, null, null)
        );

        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Portátiles\",\"clasessId\":\"" + clasess.getId() + "\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.codigo").value("102020"));
    }

    @Test
    @DisplayName("POST rechaza una Clasess inexistente")
    void create_returnsNotFoundWhenClassDoesNotExist() throws Exception {
        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Inalámbricos\",\"clasessId\":\"" + UUID.randomUUID() + "\"}"))
                .andExpect(status().isNotFound());

        assertThat(subclaseRepository.count()).isZero();
    }

    @Test
    @DisplayName("POST rechaza un nombre vacío")
    void create_rejectsBlankName() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");

        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"   \",\"clasessId\":\"" + clasess.getId() + "\"}"))
                .andExpect(status().isBadRequest());

        assertThat(subclaseRepository.count()).isZero();
    }

    @Test
    @DisplayName("POST rechaza una subclase duplicada dentro de la misma Clasess")
    void create_rejectsDuplicateName() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );

        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Inalámbricos\",\"clasessId\":\"" + clasess.getId() + "\"}"))
                .andExpect(status().isConflict());

        assertThat(subclaseRepository.count()).isEqualTo(1);
    }

    @Test
    @DisplayName("GET lista las subclases con código String")
    void findAll_returnsPersistedSubclases() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        subclaseRepository.saveAndFlush(
                new Subclase(null, "101020", "Portátiles", clasess, null, null)
        );
        subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2))
                .andExpect(jsonPath("$.data[0].codigo").value("101010"))
                .andExpect(jsonPath("$.data[1].codigo").value("101020"));
    }

    @Test
    @DisplayName("GET devuelve una lista vacía cuando no existen subclases")
    void findAll_returnsEmptyList() throws Exception {
        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    @DisplayName("GET lista recupera subclases desde Redis")
    void findAll_usesRedisCache() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombre").value("Inalámbricos"));

        subclaseRepository.deleteAll();
        subclaseRepository.flush();

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].nombre").value("Inalámbricos"));

        assertThat(cache(LIST_CACHE).get("all")).isNotNull();
    }

    @Test
    @DisplayName("GET por ID devuelve una subclase con su jerarquía")
    void findById_returnsExistingSubclase() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        Subclase saved = subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );

        mockMvc.perform(get(BASE_URL + "/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.id").value(saved.getId().toString()))
                .andExpect(jsonPath("$.data.codigo").value("101010"))
                .andExpect(jsonPath("$.data.nombre").value("Inalámbricos"))
                .andExpect(jsonPath("$.data.categoria").value("Audio"))
                .andExpect(jsonPath("$.data.clase").value("Audífonos"));
    }

    @Test
    @DisplayName("GET por ID responde 404 cuando la subclase no existe")
    void findById_returnsNotFound() throws Exception {
        mockMvc.perform(get(BASE_URL + "/" + UUID.randomUUID()))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    @DisplayName("GET por ID responde 400 cuando el UUID es inválido")
    void findById_rejectsInvalidUuid() throws Exception {
        mockMvc.perform(get(BASE_URL + "/uuid-invalido"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET por ID recupera subclase desde Redis")
    void findById_usesRedisCache() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        Subclase saved = subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );

        mockMvc.perform(get(BASE_URL + "/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nombre").value("Inalámbricos"));

        subclaseRepository.deleteAll();
        subclaseRepository.flush();

        mockMvc.perform(get(BASE_URL + "/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nombre").value("Inalámbricos"));

        assertThat(cache(DETAIL_CACHE).get(saved.getId())).isNotNull();
    }

    @Test
    @DisplayName("PUT actualiza el nombre y conserva código y jerarquía")
    void update_persistsNameAndKeepsCodeAndHierarchy() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        Subclase saved = subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );

        mockMvc.perform(put(BASE_URL + "/" + saved.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Audífonos inalámbricos\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.codigo").value("101010"))
                .andExpect(jsonPath("$.data.nombre").value("Audífonos inalámbricos"))
                .andExpect(jsonPath("$.data.categoria").value("Audio"))
                .andExpect(jsonPath("$.data.clase").value("Audífonos"));

        Subclase updated = subclaseRepository.findById(saved.getId()).orElseThrow();
        assertThat(updated.getNombre()).isEqualTo("Audífonos inalámbricos");
        assertThat(updated.getCodigo()).isEqualTo("101010");
        assertThat(updated.getClasess().getId()).isEqualTo(clasess.getId());
    }

    @Test
    @DisplayName("POST invalida la caché Redis de subclases")
    void create_evictsRedisCaches() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );

        mockMvc.perform(get(BASE_URL)).andExpect(status().isOk());
        assertThat(cache(LIST_CACHE).get("all")).isNotNull();

        mockMvc.perform(post(BASE_URL)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Bluetooth\",\"clasessId\":\"" + clasess.getId() + "\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get(BASE_URL))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(2));
    }

    @Test
    @DisplayName("PUT invalida la caché Redis de detalle de subclases")
    void update_evictsRedisDetailCache() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        Subclase saved = subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );

        mockMvc.perform(get(BASE_URL + "/" + saved.getId())).andExpect(status().isOk());
        assertThat(cache(DETAIL_CACHE).get(saved.getId())).isNotNull();

        mockMvc.perform(put(BASE_URL + "/" + saved.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Audífonos inalámbricos\"}"))
                .andExpect(status().isOk());

        mockMvc.perform(get(BASE_URL + "/" + saved.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.nombre").value("Audífonos inalámbricos"));
    }

    @Test
    @DisplayName("PUT rechaza un nombre duplicado dentro de la misma Clasess")
    void update_rejectsDuplicateName() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        Subclase first = subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );
        subclaseRepository.saveAndFlush(
                new Subclase(null, "101020", "Bluetooth", clasess, null, null)
        );

        mockMvc.perform(put(BASE_URL + "/" + first.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Bluetooth\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("PUT responde 404 para una subclase inexistente")
    void update_returnsNotFoundForMissingSubclase() throws Exception {
        mockMvc.perform(put(BASE_URL + "/" + UUID.randomUUID())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Bluetooth\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("PUT responde 400 cuando el nombre está vacío")
    void update_rejectsBlankName() throws Exception {
        Clasess clasess = saveClasess("Audio", "10", "Audífonos", "1010");
        Subclase saved = subclaseRepository.saveAndFlush(
                new Subclase(null, "101010", "Inalámbricos", clasess, null, null)
        );

        mockMvc.perform(put(BASE_URL + "/" + saved.getId())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"\"}"))
                .andExpect(status().isBadRequest());
    }

    private Clasess saveClasess(String categoriaNombre, String categoriaCodigo, String nombre, String codigo) {
        Categoria categoria = categoriaRepository.saveAndFlush(
                new Categoria(null, categoriaNombre, categoriaCodigo, null, null)
        );
        return clasessRepository.saveAndFlush(
                new Clasess(null, codigo, nombre, categoria, null, null)
        );
    }

    private Cache cache(String name) {
        Cache cache = cacheManager.getCache(name);
        assertThat(cache).as("La caché %s debe existir", name).isNotNull();
        return cache;
    }

    private void clearCaches() {
        Cache listCache = cacheManager.getCache(LIST_CACHE);
        if (listCache != null) {
            listCache.clear();
        }

        Cache detailCache = cacheManager.getCache(DETAIL_CACHE);
        if (detailCache != null) {
            detailCache.clear();
        }
    }
}
