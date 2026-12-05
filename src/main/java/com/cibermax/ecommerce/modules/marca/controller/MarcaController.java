package com.cibermax.ecommerce.modules.marca.controller;

import com.cibermax.ecommerce.modules.marca.dto.request.MarcaCreateRequest;
import com.cibermax.ecommerce.modules.marca.dto.request.MarcaCreateForm;
import com.cibermax.ecommerce.modules.marca.dto.response.MarcaResponse;
import com.cibermax.ecommerce.modules.marca.service.MarcaService;
import com.cibermax.ecommerce.shared.response.ApiResult;
import com.cibermax.ecommerce.shared.response.ErrorResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@Tag(name = "Marcas", description = "API REST para registrar y listar marcas del ecommerce")
public class MarcaController {

    private final MarcaService marcaService;

    public MarcaController(MarcaService marcaService) {
        this.marcaService = marcaService;
    }

    @Operation(
            summary = "Crear marca",
            description = "Registra una marca con nombre único, ignorando espacios al inicio y al final."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Marca creada correctamente"),
            @ApiResponse(
                    responseCode = "400",
                    description = "Datos de entrada inválidos",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(
                    responseCode = "409",
                    description = "Ya existe una marca con ese nombre",
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = ErrorResponse.class))
            ),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor")
    })
    @PostMapping("/api/v1/marcas")
    @ResponseBody
    @PreAuthorize("hasAuthority('MARCA_CREAR')")
    public ResponseEntity<ApiResult<MarcaResponse>> create(
            @Valid @RequestBody MarcaCreateRequest request
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(marcaService.create(request));
    }

    @Operation(
            summary = "Listar marcas",
            description = "Obtiene todas las marcas ordenadas alfabéticamente por nombre."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Marcas obtenidas correctamente"),
            @ApiResponse(responseCode = "500", description = "Error interno del servidor")
    })
    @GetMapping("/api/v1/marcas")
    @ResponseBody
    @PreAuthorize("hasAuthority('MARCA_LISTAR')")
    public ResponseEntity<ApiResult<List<MarcaResponse>>> findAll() {
        return ResponseEntity.ok(marcaService.findAll());
    }

    @GetMapping("/marcas")
    @PreAuthorize("hasAuthority('MARCA_LISTAR')")
    public String viewList(Model model) {
        addAdminContext(model);
        model.addAttribute("marcas", marcaService.findAll().data());
        return "marca/listar";
    }

    @GetMapping("/marcas/nuevo")
    @PreAuthorize("hasAuthority('MARCA_CREAR')")
    public String viewCreate(Model model) {
        addAdminContext(model);
        if (!model.containsAttribute("marca")) {
            model.addAttribute("marca", new MarcaCreateForm());
        }
        return "marca/crear";
    }

    @PostMapping("/marcas")
    @PreAuthorize("hasAuthority('MARCA_CREAR')")
    public String createFromForm(
            @Valid @ModelAttribute("marca") MarcaCreateForm form,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        addAdminContext(model);
        if (bindingResult.hasErrors()) {
            return "marca/crear";
        }

        try {
            marcaService.create(new MarcaCreateRequest(form.getNombre()));
            redirectAttributes.addFlashAttribute("success", "Marca registrada correctamente");
            return "redirect:/marcas";
        } catch (RuntimeException exception) {
            model.addAttribute(
                    "error",
                    exception.getMessage() == null ? "No se pudo registrar la marca" : exception.getMessage()
            );
            return "marca/crear";
        }
    }

    private void addAdminContext(Model model) {
        model.addAttribute("usuarioNombre", "Jack Pérez");
        model.addAttribute("usuarioRol", "Administrador");
        model.addAttribute("usuarioFoto", null);
    }
}
