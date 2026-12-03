package com.cibermax.ecommerce.modules.empleado.controller;

import com.cibermax.ecommerce.modules.empleado.dto.request.EmpleadoCreateRequest;
import com.cibermax.ecommerce.modules.empleado.dto.request.EmpleadoRolesRequest;
import com.cibermax.ecommerce.modules.empleado.dto.request.EmpleadoUpdateRequest;
import com.cibermax.ecommerce.modules.empleado.dto.response.DocumentoConsultaResponse;
import com.cibermax.ecommerce.modules.empleado.dto.response.EmpleadoResponse;
import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;
import com.cibermax.ecommerce.modules.empleado.service.EmpleadoService;
import com.cibermax.ecommerce.modules.usuario.enums.Rol;
import com.cibermax.ecommerce.shared.response.ApiResult;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Set;
import java.util.UUID;

@Controller
@Tag(name = "Empleados", description = "Gestión administrativa de empleados")
public class EmpleadoController {

    private final EmpleadoService empleadoService;

    public EmpleadoController(EmpleadoService empleadoService) {
        this.empleadoService = empleadoService;
    }

    @Operation(summary = "Listar empleados")
    @GetMapping("/api/v1/empleados")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_LISTAR')")
    public ResponseEntity<ApiResult<Page<EmpleadoResponse>>> findAll(
            @PageableDefault(size = 20, sort = "apellidos") Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResult.success("Empleados obtenidos correctamente", empleadoService.findAll(pageable)));
    }

    @Operation(summary = "Buscar empleados por nombre o apellido")
    @GetMapping("/api/v1/empleados/buscar")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_LISTAR')")
    public ResponseEntity<ApiResult<Page<EmpleadoResponse>>> search(
            @RequestParam String q,
            @PageableDefault(size = 20, sort = "apellidos") Pageable pageable
    ) {
        return ResponseEntity.ok(ApiResult.success("Búsqueda realizada correctamente", empleadoService.search(q, pageable)));
    }

    @Operation(summary = "Obtener empleado por ID")
    @GetMapping("/api/v1/empleados/{id}")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_LEER')")
    public ResponseEntity<ApiResult<EmpleadoResponse>> findById(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResult.success("Empleado obtenido correctamente", empleadoService.findById(id)));
    }

    @Operation(summary = "Buscar empleado por documento")
    @GetMapping("/api/v1/empleados/documento")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_LEER')")
    public ResponseEntity<ApiResult<EmpleadoResponse>> findByDocument(
            @RequestParam TipoDocumento tipoDocumento,
            @RequestParam String numeroDocumento
    ) {
        return ResponseEntity.ok(ApiResult.success(
                "Empleado obtenido correctamente",
                empleadoService.findByDocument(tipoDocumento, numeroDocumento)
        ));
    }

    @Operation(summary = "Consultar documento en Factiliza")
    @GetMapping("/api/v1/empleados/documentos/{tipoDocumento}/{numeroDocumento}")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_CONSULTAR_DOCUMENTO')")
    public ResponseEntity<ApiResult<DocumentoConsultaResponse>> consultDocument(
            @PathVariable TipoDocumento tipoDocumento,
            @PathVariable String numeroDocumento
    ) {
        return ResponseEntity.ok(ApiResult.success(
                "Documento consultado correctamente",
                empleadoService.consultDocument(tipoDocumento, numeroDocumento)
        ));
    }

    @Operation(summary = "Actualizar información personal del empleado")
    @PutMapping("/api/v1/empleados/{id}")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_ACTUALIZAR')")
    public ResponseEntity<ApiResult<EmpleadoResponse>> update(
            @PathVariable UUID id,
            @Valid @RequestBody EmpleadoUpdateRequest request
    ) {
        return ResponseEntity.ok(ApiResult.success(
                "Empleado actualizado correctamente",
                empleadoService.update(id, request)
        ));
    }

    @Operation(summary = "Actualizar fotografía del empleado")
    @PostMapping(value = "/api/v1/empleados/{id}/fotografia", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_ACTUALIZAR')")
    public ResponseEntity<ApiResult<EmpleadoResponse>> updatePhoto(
            @PathVariable UUID id,
            @RequestParam MultipartFile fotoPerfil
    ) {
        return ResponseEntity.ok(ApiResult.success(
                "Fotografía actualizada correctamente",
                empleadoService.updatePhoto(id, fotoPerfil)
        ));
    }

    @Operation(summary = "Activar empleado")
    @PatchMapping("/api/v1/empleados/{id}/activar")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_ACTIVAR')")
    public ResponseEntity<ApiResult<EmpleadoResponse>> activate(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResult.success("Empleado activado correctamente", empleadoService.activate(id)));
    }

    @Operation(summary = "Desactivar empleado")
    @PatchMapping("/api/v1/empleados/{id}/desactivar")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_DESACTIVAR')")
    public ResponseEntity<ApiResult<EmpleadoResponse>> deactivate(@PathVariable UUID id) {
        return ResponseEntity.ok(ApiResult.success("Empleado desactivado correctamente", empleadoService.deactivate(id)));
    }

    @Operation(summary = "Asignar roles a un empleado")
    @PutMapping("/api/v1/empleados/{id}/roles")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_ASIGNAR_ROLES')")
    public ResponseEntity<ApiResult<EmpleadoResponse>> assignRoles(
            @PathVariable UUID id,
            @Valid @RequestBody EmpleadoRolesRequest request
    ) {
        return ResponseEntity.ok(ApiResult.success("Roles asignados correctamente", empleadoService.assignRoles(id, request)));
    }

    @Operation(summary = "Retirar un rol de un empleado")
    @DeleteMapping("/api/v1/empleados/{id}/roles/{rol}")
    @ResponseBody
    @PreAuthorize("hasAuthority('EMPLEADO_RETIRAR_ROLES')")
    public ResponseEntity<ApiResult<EmpleadoResponse>> removeRole(
            @PathVariable UUID id,
            @PathVariable Rol rol
    ) {
        return ResponseEntity.ok(ApiResult.success("Rol retirado correctamente", empleadoService.removeRole(id, rol)));
    }

    @GetMapping("/empleados")
    @PreAuthorize("hasAuthority('EMPLEADO_LISTAR')")
    public String viewList(
            @PageableDefault(size = 20, sort = "apellidos") Pageable pageable,
            Model model
    ) {
        addAdminContext(model);
        model.addAttribute("empleados", empleadoService.findAllForPublicView(pageable));
        return "empleado/listar";
    }

    @GetMapping("/empleados/nuevo")
    @PreAuthorize("hasAuthority('EMPLEADO_CREAR')")
    public String viewCreate(Model model) {
        addAdminContext(model);
        if (!model.containsAttribute("empleado")) {
            model.addAttribute("empleado", new EmpleadoCreateRequest());
        }
        addFormOptions(model);
        return "empleado/crear";
    }

    @PostMapping(value = "/empleados", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('EMPLEADO_CREAR')")
    public String createFromForm(
            @Valid @ModelAttribute("empleado") EmpleadoCreateRequest request,
            BindingResult bindingResult,
            @RequestParam(name = "fotoPerfil", required = false) MultipartFile fotoPerfil,
            RedirectAttributes redirectAttributes,
            Model model
    ) {
        if (bindingResult.hasErrors()) {
            addAdminContext(model);
            addFormOptions(model);
            return "empleado/crear";
        }
        try {
            empleadoService.create(request, fotoPerfil);
            redirectAttributes.addFlashAttribute("success", "Empleado registrado correctamente");
            return "redirect:/empleados";
        } catch (RuntimeException exception) {
            addAdminContext(model);
            addFormOptions(model);
            model.addAttribute(
                    "error",
                    exception.getMessage() == null
                            ? "No se pudo registrar el empleado"
                            : exception.getMessage()
            );
            return "empleado/crear";
        }
    }

    private void addFormOptions(Model model) {
        model.addAttribute("tiposDocumento", List.of(TipoDocumento.values()));
        model.addAttribute("rolesDisponibles", Set.of(Rol.ADMINISTRADOR, Rol.VENDEDOR, Rol.ALMACENERO));
    }

    private void addAdminContext(Model model) {
        model.addAttribute("usuarioNombre", "Jack Pérez");
        model.addAttribute("usuarioRol", "Administrador");
        model.addAttribute("usuarioFoto", null);
    }

    @GetMapping("/empleados/{id}")
    @PreAuthorize("hasAuthority('EMPLEADO_LEER')")
    public String viewDetails(@PathVariable UUID id, Model model) {
        addAdminContext(model);
        EmpleadoResponse employee = empleadoService.findByIdForPublicView(id);
        model.addAttribute("empleado", employee);
        model.addAttribute("fotoPerfilUrl", photoUrl(employee.fotoPerfil()));
        model.addAttribute("rolesDisponibles", Set.of(Rol.ADMINISTRADOR, Rol.VENDEDOR, Rol.ALMACENERO));
        return "empleado/detalle";
    }

    @GetMapping("/empleados/{id}/editar")
    @PreAuthorize("hasAuthority('EMPLEADO_ACTUALIZAR')")
    public String viewEdit(@PathVariable UUID id, Model model) {
        addAdminContext(model);
        EmpleadoResponse current = empleadoService.findByIdForPublicView(id);
        addEditContext(model, id, current);
        return "empleado/editar";
    }

    @PostMapping("/empleados/{id}/editar")
    @PreAuthorize("hasAuthority('EMPLEADO_ACTUALIZAR')")
    public String updateFromForm(
            @PathVariable UUID id,
            @Valid @ModelAttribute("empleado") EmpleadoUpdateRequest request,
            BindingResult bindingResult,
            Model model,
            RedirectAttributes redirectAttributes
    ) {
        addAdminContext(model);
        model.addAttribute("empleadoId", id);
        EmpleadoResponse current = empleadoService.findByIdForPublicView(id);
        addEditDisplayContext(model, id, current);
        if (bindingResult.hasErrors()) {
            return "empleado/editar";
        }
        try {
            empleadoService.updateForPublicView(id, request);
            redirectAttributes.addFlashAttribute("success", "Empleado actualizado correctamente");
            return "redirect:/empleados";
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("error", messageOf(exception));
            return "redirect:/empleados/" + id + "/editar";
        }
    }

    private void addEditContext(Model model, UUID id, EmpleadoResponse current) {
        model.addAttribute("empleado", toUpdateRequest(current));
        addEditDisplayContext(model, id, current);
    }

    private void addEditDisplayContext(Model model, UUID id, EmpleadoResponse current) {
        model.addAttribute("empleadoId", id);
        model.addAttribute("email", current.email());
        model.addAttribute("fotoPerfil", current.fotoPerfil());
        model.addAttribute("fotoPerfilUrl", photoUrl(current.fotoPerfil()));
        model.addAttribute("empleadoActivo", current.active());
        model.addAttribute("rolesActuales", current.roles());
        addFormOptions(model);
    }

    @PostMapping(value = "/empleados/{id}/fotografia", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasAuthority('EMPLEADO_ACTUALIZAR')")
    public String updatePhotoFromForm(
            @PathVariable UUID id,
            @RequestParam MultipartFile fotoPerfil,
            RedirectAttributes redirectAttributes
    ) {
        try {
            empleadoService.updatePhotoForPublicView(id, fotoPerfil);
            redirectAttributes.addFlashAttribute("success", "Fotografía actualizada correctamente");
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("error", messageOf(exception));
        }
        return "redirect:/empleados";
    }

    @PostMapping("/empleados/{id}/activar")
    @PreAuthorize("hasAuthority('EMPLEADO_ACTIVAR')")
    public String activateFromView(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            empleadoService.activateForPublicView(id);
            redirectAttributes.addFlashAttribute("success", "Empleado activado correctamente");
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("error", messageOf(exception));
        }
        return "redirect:/empleados";
    }

    @PostMapping("/empleados/{id}/desactivar")
    @PreAuthorize("hasAuthority('EMPLEADO_DESACTIVAR')")
    public String deactivateFromView(@PathVariable UUID id, RedirectAttributes redirectAttributes) {
        try {
            empleadoService.deactivateForPublicView(id);
            redirectAttributes.addFlashAttribute("success", "Empleado desactivado correctamente");
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("error", messageOf(exception));
        }
        return "redirect:/empleados";
    }

    @PostMapping("/empleados/{id}/roles")
    @PreAuthorize("hasAuthority('EMPLEADO_ASIGNAR_ROLES')")
    public String assignRolesFromView(
            @PathVariable UUID id,
            @RequestParam(name = "roles", required = false) Set<Rol> roles,
            RedirectAttributes redirectAttributes
    ) {
        try {
            empleadoService.assignRolesForPublicView(id, new EmpleadoRolesRequest(roles));
            redirectAttributes.addFlashAttribute("success", "Roles actualizados correctamente");
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("error", messageOf(exception));
        }
        return "redirect:/empleados";
    }

    @PostMapping("/empleados/{id}/roles/{rol}/retirar")
    @PreAuthorize("hasAuthority('EMPLEADO_RETIRAR_ROLES')")
    public String removeRoleFromView(
            @PathVariable UUID id,
            @PathVariable Rol rol,
            RedirectAttributes redirectAttributes
    ) {
        try {
            empleadoService.removeRoleForPublicView(id, rol);
            redirectAttributes.addFlashAttribute("success", "Rol retirado correctamente");
        } catch (RuntimeException exception) {
            redirectAttributes.addFlashAttribute("error", messageOf(exception));
        }
        return "redirect:/empleados";
    }

    private EmpleadoUpdateRequest toUpdateRequest(EmpleadoResponse employee) {
        EmpleadoUpdateRequest request = new EmpleadoUpdateRequest();
        request.setNombres(employee.nombres());
        request.setApellidos(employee.apellidos());
        request.setTipoDocumento(employee.tipoDocumento());
        request.setNumeroDocumento(employee.numeroDocumento());
        request.setFechaNacimiento(employee.fechaNacimiento());
        request.setCelularPrincipal(employee.celularPrincipal());
        request.setCelularSecundario(employee.celularSecundario());
        return request;
    }

    private String messageOf(RuntimeException exception) {
        return exception.getMessage() == null ? "No se pudo completar la operación" : exception.getMessage();
    }

    private String photoUrl(String relativePath) {
        return relativePath == null || relativePath.isBlank()
                ? null
                : "/uploads/profile/" + relativePath;
    }
}
