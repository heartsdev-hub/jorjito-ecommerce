package com.cibermax.ecommerce.modules.marca.controller;

import com.cibermax.ecommerce.modules.marca.dto.request.MarcaCreateRequest;
import com.cibermax.ecommerce.modules.marca.dto.request.MarcaUpdateRequest;
import com.cibermax.ecommerce.modules.marca.dto.response.MarcaResponse;
import com.cibermax.ecommerce.modules.marca.service.MarcaService;
import com.cibermax.ecommerce.shared.exception.DuplicateResourceException;
import com.cibermax.ecommerce.shared.exception.GlobalExceptionHandler;
import com.cibermax.ecommerce.shared.exception.ResourceNotFoundException;
import com.cibermax.ecommerce.shared.response.ApiResult;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(MarcaController.class)
@Import(GlobalExceptionHandler.class)
@WithMockUser(username = "marca-test", authorities = {"MARCA_CREAR", "MARCA_LISTAR", "MARCA_ACTUALIZAR"})
class MarcaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private MarcaService marcaService;

    @Test
    void create_returnsCreated() throws Exception {
        MarcaResponse response = new MarcaResponse(UUID.randomUUID(), "Logitech", null, null);
        when(marcaService.create(any(MarcaCreateRequest.class)))
                .thenReturn(ApiResult.success("Marca creada correctamente", response));

        mockMvc.perform(post("/api/v1/marcas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Logitech\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.nombre").value("Logitech"));
    }

    @Test
    void create_returnsBadRequestWhenNameIsMissing() throws Exception {
        mockMvc.perform(post("/api/v1/marcas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.nombre").value("El nombre de la marca es obligatorio"));

        verify(marcaService, never()).create(any(MarcaCreateRequest.class));
    }

    @Test
    void create_returnsConflictWhenNameAlreadyExists() throws Exception {
        when(marcaService.create(any(MarcaCreateRequest.class)))
                .thenThrow(new DuplicateResourceException("Ya existe una marca con el nombre indicado"));

        mockMvc.perform(post("/api/v1/marcas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Logitech\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void findAll_returnsOkWithBrands() throws Exception {
        MarcaResponse response = new MarcaResponse(UUID.randomUUID(), "Logitech", null, null);
        when(marcaService.findAll()).thenReturn(ApiResult.success(
                "Marcas obtenidas correctamente", java.util.List.of(response)
        ));

        mockMvc.perform(get("/api/v1/marcas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data[0].nombre").value("Logitech"));
    }

    @Test
    void findAll_returnsEmptyList() throws Exception {
        when(marcaService.findAll()).thenReturn(ApiResult.success(
                "Marcas obtenidas correctamente", java.util.List.of()
        ));

        mockMvc.perform(get("/api/v1/marcas"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data").isEmpty());
    }

    @Test
    void update_returnsOk() throws Exception {
        UUID id = UUID.randomUUID();
        MarcaResponse response = new MarcaResponse(id, "Logitech G", null, null);
        when(marcaService.update(any(UUID.class), any(MarcaUpdateRequest.class)))
                .thenReturn(ApiResult.success("Marca actualizada correctamente", response));

        mockMvc.perform(put("/api/v1/marcas/{id}", id)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Logitech G\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.nombre").value("Logitech G"));
    }

    @Test
    void update_returnsBadRequestWhenNameIsMissing() throws Exception {
        mockMvc.perform(put("/api/v1/marcas/{id}", UUID.randomUUID())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.nombre").value("El nombre de la marca es obligatorio"));

        verify(marcaService, never()).update(any(UUID.class), any(MarcaUpdateRequest.class));
    }

    @Test
    void update_returnsNotFoundWhenBrandDoesNotExist() throws Exception {
        UUID id = UUID.randomUUID();
        when(marcaService.update(any(UUID.class), any(MarcaUpdateRequest.class)))
                .thenThrow(new ResourceNotFoundException("No se encontró la marca con id: " + id));

        mockMvc.perform(put("/api/v1/marcas/{id}", id)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nombre\":\"Logitech G\"}"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }

    @Test
    void viewCreate_exposesBrandForm() throws Exception {
        mockMvc.perform(get("/marcas/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("marca/crear"))
                .andExpect(model().attributeExists("marca"));
    }

    @Test
    void viewList_exposesBrands() throws Exception {
        when(marcaService.findAll()).thenReturn(ApiResult.success(
                "Marcas obtenidas correctamente", java.util.List.of()
        ));

        mockMvc.perform(get("/marcas"))
                .andExpect(status().isOk())
                .andExpect(view().name("marca/listar"))
                .andExpect(model().attributeExists("marcas"));
    }

    @Test
    void viewEdit_exposesBrandForm() throws Exception {
        UUID id = UUID.randomUUID();
        when(marcaService.findById(id)).thenReturn(ApiResult.success(
                "Marca obtenida correctamente", new MarcaResponse(id, "Logitech", null, null)
        ));

        mockMvc.perform(get("/marcas/{id}/editar", id))
                .andExpect(status().isOk())
                .andExpect(view().name("marca/editar"))
                .andExpect(model().attribute("marcaId", id))
                .andExpect(model().attributeExists("marca"));
    }

    @Test
    void createFromForm_redirectsAfterSuccessfulCreation() throws Exception {
        when(marcaService.create(any(MarcaCreateRequest.class)))
                .thenReturn(ApiResult.success("Marca creada correctamente", null));

        mockMvc.perform(post("/marcas")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("nombre", "Logitech"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/marcas"));
    }

    @Test
    void updateFromForm_redirectsAfterSuccessfulUpdate() throws Exception {
        UUID id = UUID.randomUUID();
        when(marcaService.update(any(UUID.class), any(MarcaUpdateRequest.class)))
                .thenReturn(ApiResult.success("Marca actualizada correctamente", null));

        mockMvc.perform(post("/marcas/{id}", id)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                        .param("nombre", "Logitech G"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/marcas"));
    }
}
