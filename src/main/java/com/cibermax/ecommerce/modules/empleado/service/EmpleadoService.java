package com.cibermax.ecommerce.modules.empleado.service;

import com.cibermax.ecommerce.modules.empleado.dto.request.EmpleadoCreateRequest;
import com.cibermax.ecommerce.modules.empleado.dto.request.EmpleadoRolesRequest;
import com.cibermax.ecommerce.modules.empleado.dto.request.EmpleadoUpdateRequest;
import com.cibermax.ecommerce.modules.empleado.dto.response.DocumentoConsultaResponse;
import com.cibermax.ecommerce.modules.empleado.dto.response.EmpleadoResponse;
import com.cibermax.ecommerce.modules.empleado.entity.Empleado;
import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;
import com.cibermax.ecommerce.modules.empleado.mapper.EmpleadoMapper;
import com.cibermax.ecommerce.modules.empleado.repository.EmpleadoRepository;
import com.cibermax.ecommerce.modules.usuario.entity.Usuario;
import com.cibermax.ecommerce.modules.usuario.enums.Permiso;
import com.cibermax.ecommerce.modules.usuario.enums.Rol;
import com.cibermax.ecommerce.modules.usuario.repository.UsuarioRepository;
import com.cibermax.ecommerce.shared.exception.DuplicateResourceException;
import com.cibermax.ecommerce.shared.exception.ResourceNotFoundException;
import com.cibermax.ecommerce.shared.integration.factiliza.client.FactilizaClient;
import com.cibermax.ecommerce.shared.storage.ProfilePhotoStorage;
import com.cibermax.ecommerce.modules.auth.service.AuthSessionService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class EmpleadoService {

    private static final Set<Rol> EMPLOYEE_ROLES = Set.of(
            Rol.ADMINISTRADOR,
            Rol.VENDEDOR,
            Rol.ALMACENERO
    );

    private final EmpleadoRepository empleadoRepository;
    private final UsuarioRepository usuarioRepository;
    private final EmpleadoMapper empleadoMapper;
    private final PasswordEncoder passwordEncoder;
    private final FactilizaClient factilizaClient;
    private final ProfilePhotoStorage profilePhotoStorage;
    private final AuthSessionService authSessionService;

    public EmpleadoService(
            EmpleadoRepository empleadoRepository,
            UsuarioRepository usuarioRepository,
            EmpleadoMapper empleadoMapper,
            PasswordEncoder passwordEncoder,
            FactilizaClient factilizaClient,
            ProfilePhotoStorage profilePhotoStorage,
            AuthSessionService authSessionService
    ) {
        this.empleadoRepository = empleadoRepository;
        this.usuarioRepository = usuarioRepository;
        this.empleadoMapper = empleadoMapper;
        this.passwordEncoder = passwordEncoder;
        this.factilizaClient = factilizaClient;
        this.profilePhotoStorage = profilePhotoStorage;
        this.authSessionService = authSessionService;
    }

    @PreAuthorize("hasAuthority('EMPLEADO_LISTAR')")
    @Transactional(readOnly = true)
    public Page<EmpleadoResponse> findAll(Pageable pageable) {
        requirePermission(Permiso.EMPLEADO_LISTAR);
        return empleadoRepository.findAll(pageable).map(empleadoMapper::toResponse);
    }

    @Transactional(readOnly = true)
    public Page<EmpleadoResponse> findAllForPublicView(Pageable pageable) {
        return empleadoRepository.findAll(pageable).map(empleadoMapper::toResponse);
    }

    @PreAuthorize("hasAuthority('EMPLEADO_LEER')")
    @Transactional(readOnly = true)
    public EmpleadoResponse findById(UUID id) {
        requirePermission(Permiso.EMPLEADO_LEER);
        return empleadoMapper.toResponse(findEmployee(id));
    }

    @Transactional(readOnly = true)
    public EmpleadoResponse findByIdForPublicView(UUID id) {
        return empleadoMapper.toResponse(findEmployee(id));
    }

    @PreAuthorize("hasAuthority('EMPLEADO_LISTAR')")
    @Transactional(readOnly = true)
    public Page<EmpleadoResponse> search(String query, Pageable pageable) {
        requirePermission(Permiso.EMPLEADO_LISTAR);
        String normalizedQuery = normalizeRequired(query, "El texto de búsqueda es obligatorio");
        return empleadoRepository
                .findByNombresContainingIgnoreCaseOrApellidosContainingIgnoreCase(
                        normalizedQuery,
                        normalizedQuery,
                        pageable
                )
                .map(empleadoMapper::toResponse);
    }

    @PreAuthorize("hasAuthority('EMPLEADO_LEER')")
    @Transactional(readOnly = true)
    public EmpleadoResponse findByDocument(TipoDocumento tipoDocumento, String numeroDocumento) {
        requirePermission(Permiso.EMPLEADO_LEER);
        String document = normalizeAndValidateDocument(tipoDocumento, numeroDocumento);
        Empleado employee = empleadoRepository.findByTipoDocumentoAndNumeroDocumento(tipoDocumento, document)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el empleado con el documento indicado"));
        return empleadoMapper.toResponse(employee);
    }

    @PreAuthorize("hasAuthority('EMPLEADO_CREAR')")
    @Transactional
    public EmpleadoResponse create(EmpleadoCreateRequest request, MultipartFile photo) {
        validatePassword(request);

        String email = normalizeEmail(request.getEmail());
        String document = normalizeAndValidateDocument(request.getTipoDocumento(), request.getNumeroDocumento());
        validateRoles(request.getRoles());

        if (usuarioRepository.existsByEmailIgnoreCase(email)) {
            throw new DuplicateResourceException("Ya existe un usuario con el correo indicado");
        }
        if (empleadoRepository.existsByTipoDocumentoAndNumeroDocumento(request.getTipoDocumento(), document)) {
            throw new DuplicateResourceException("Ya existe un empleado con el documento indicado");
        }

        Usuario usuario = new Usuario();
        usuario.setEmail(email);
        usuario.setPassword(passwordEncoder.encode(request.getPassword()));
        usuario.setGoogleId(null);
        usuario.setEmailVerified(false);
        usuario.setActive(request.getActive() == null || request.getActive());
        usuario.setRoles(new HashSet<>(request.getRoles()));
        usuario.setLastLoginAt(null);

        Usuario savedUser = usuarioRepository.saveAndFlush(usuario);
        Empleado employee = empleadoMapper.toEntity(request);
        employee.setUsuario(savedUser);
        employee.setNumeroDocumento(document);
        employee.setNombres(normalizeRequired(request.getNombres(), "Los nombres son obligatorios"));
        employee.setApellidos(normalizeRequired(request.getApellidos(), "Los apellidos son obligatorios"));
        employee.setCelularPrincipal(normalizeRequired(request.getCelularPrincipal(), "El celular principal es obligatorio"));
        employee.setCelularSecundario(normalizeOptional(request.getCelularSecundario()));

        String storedPhoto = null;
        try {
            storedPhoto = profilePhotoStorage.store(photo);
            employee.setFotoPerfil(storedPhoto);
            Empleado savedEmployee = empleadoRepository.saveAndFlush(employee);
            return empleadoMapper.toResponse(savedEmployee);
        } catch (RuntimeException exception) {
            if (storedPhoto != null) {
                profilePhotoStorage.delete(storedPhoto);
            }
            throw exception;
        }
    }

    @PreAuthorize("hasAuthority('EMPLEADO_ACTUALIZAR')")
    @Transactional
    public EmpleadoResponse update(UUID id, EmpleadoUpdateRequest request) {
        requirePermission(Permiso.EMPLEADO_ACTUALIZAR);
        return updateInternal(id, request);
    }

    @Transactional
    public EmpleadoResponse updateForPublicView(UUID id, EmpleadoUpdateRequest request) {
        return updateInternal(id, request);
    }

    private EmpleadoResponse updateInternal(UUID id, EmpleadoUpdateRequest request) {
        Empleado employee = findEmployee(id);
        String document = normalizeAndValidateDocument(request.getTipoDocumento(), request.getNumeroDocumento());

        if (empleadoRepository.existsByTipoDocumentoAndNumeroDocumentoAndIdNot(
                request.getTipoDocumento(), document, id
        )) {
            throw new DuplicateResourceException("Ya existe otro empleado con el documento indicado");
        }

        empleadoMapper.updateEntity(request, employee);
        employee.setNumeroDocumento(document);
        employee.setNombres(normalizeRequired(request.getNombres(), "Los nombres son obligatorios"));
        employee.setApellidos(normalizeRequired(request.getApellidos(), "Los apellidos son obligatorios"));
        employee.setCelularPrincipal(normalizeRequired(request.getCelularPrincipal(), "El celular principal es obligatorio"));
        employee.setCelularSecundario(normalizeOptional(request.getCelularSecundario()));

        return empleadoMapper.toResponse(empleadoRepository.saveAndFlush(employee));
    }

    @PreAuthorize("hasAuthority('EMPLEADO_ACTUALIZAR')")
    @Transactional
    public EmpleadoResponse updatePhoto(UUID id, MultipartFile photo) {
        requirePermission(Permiso.EMPLEADO_ACTUALIZAR);
        return updatePhotoInternal(id, photo);
    }

    @Transactional
    public EmpleadoResponse updatePhotoForPublicView(UUID id, MultipartFile photo) {
        return updatePhotoInternal(id, photo);
    }

    private EmpleadoResponse updatePhotoInternal(UUID id, MultipartFile photo) {
        Empleado employee = findEmployee(id);
        String previousPhoto = employee.getFotoPerfil();
        String storedPhoto = profilePhotoStorage.store(photo);

        try {
            employee.setFotoPerfil(storedPhoto);
            Empleado updated = empleadoRepository.saveAndFlush(employee);
            if (previousPhoto != null && !previousPhoto.equals(storedPhoto)) {
                profilePhotoStorage.delete(previousPhoto);
            }
            return empleadoMapper.toResponse(updated);
        } catch (RuntimeException exception) {
            if (storedPhoto != null) {
                profilePhotoStorage.delete(storedPhoto);
            }
            throw exception;
        }
    }

    @PreAuthorize("hasAuthority('EMPLEADO_ACTIVAR')")
    @Transactional
    public EmpleadoResponse activate(UUID id) {
        requirePermission(Permiso.EMPLEADO_ACTIVAR);
        return activateInternal(id);
    }

    @Transactional
    public EmpleadoResponse activateForPublicView(UUID id) {
        return activateInternal(id);
    }

    private EmpleadoResponse activateInternal(UUID id) {
        Empleado employee = findEmployee(id);
        employee.setActive(true);
        employee.getUsuario().setActive(true);
        return empleadoMapper.toResponse(empleadoRepository.saveAndFlush(employee));
    }

    @PreAuthorize("hasAuthority('EMPLEADO_DESACTIVAR')")
    @Transactional
    public EmpleadoResponse deactivate(UUID id) {
        requirePermission(Permiso.EMPLEADO_DESACTIVAR);
        return deactivateInternal(id);
    }

    @Transactional
    public EmpleadoResponse deactivateForPublicView(UUID id) {
        return deactivateInternal(id);
    }

    private EmpleadoResponse deactivateInternal(UUID id) {
        Empleado employee = findEmployee(id);
        employee.setActive(false);
        employee.getUsuario().setActive(false);
        if (authSessionService != null && employee.getUsuario().getId() != null) {
            authSessionService.revokeAll(employee.getUsuario().getId(), "ACCOUNT_DISABLED");
        }
        return empleadoMapper.toResponse(empleadoRepository.saveAndFlush(employee));
    }

    @PreAuthorize("hasAuthority('EMPLEADO_ASIGNAR_ROLES')")
    @Transactional
    public EmpleadoResponse assignRoles(UUID id, EmpleadoRolesRequest request) {
        requirePermission(Permiso.EMPLEADO_ASIGNAR_ROLES);
        return assignRolesInternal(id, request);
    }

    @Transactional
    public EmpleadoResponse assignRolesForPublicView(UUID id, EmpleadoRolesRequest request) {
        return assignRolesInternal(id, request);
    }

    private EmpleadoResponse assignRolesInternal(UUID id, EmpleadoRolesRequest request) {
        Empleado employee = findEmployee(id);
        validateRoles(request.roles());
        employee.getUsuario().setRoles(new HashSet<>(request.roles()));
        if (authSessionService != null && employee.getUsuario().getId() != null) {
            authSessionService.revokeAll(employee.getUsuario().getId(), "ROLE_CHANGED");
        }
        return empleadoMapper.toResponse(empleadoRepository.saveAndFlush(employee));
    }

    @PreAuthorize("hasAuthority('EMPLEADO_RETIRAR_ROLES')")
    @Transactional
    public EmpleadoResponse removeRole(UUID id, Rol role) {
        requirePermission(Permiso.EMPLEADO_RETIRAR_ROLES);
        return removeRoleInternal(id, role);
    }

    @Transactional
    public EmpleadoResponse removeRoleForPublicView(UUID id, Rol role) {
        return removeRoleInternal(id, role);
    }

    private EmpleadoResponse removeRoleInternal(UUID id, Rol role) {
        if (role == Rol.CLIENTE) {
            throw new IllegalArgumentException("El rol CLIENTE no corresponde a un empleado");
        }

        Empleado employee = findEmployee(id);
        Usuario usuario = employee.getUsuario();
        if (!usuario.getRoles().contains(role)) {
            throw new IllegalArgumentException("El usuario no tiene el rol indicado");
        }
        if (usuario.getRoles().size() == 1) {
            throw new IllegalArgumentException("El empleado debe conservar al menos un rol");
        }
        if (role == Rol.ADMINISTRADOR
                && usuarioRepository.countByRolesContainingAndActiveTrue(Rol.ADMINISTRADOR) <= 1) {
            throw new IllegalArgumentException("No se puede retirar el último administrador activo");
        }

        usuario.getRoles().remove(role);
        if (authSessionService != null && usuario.getId() != null) {
            authSessionService.revokeAll(usuario.getId(), "ROLE_CHANGED");
        }
        return empleadoMapper.toResponse(empleadoRepository.saveAndFlush(employee));
    }

    public DocumentoConsultaResponse consultDocument(TipoDocumento tipoDocumento, String numeroDocumento) {
        FactilizaClient.FactilizaDocument document = factilizaClient.consult(tipoDocumento, numeroDocumento);
        return new DocumentoConsultaResponse(
                document.tipoDocumento(),
                document.numero(),
                document.nombres(),
                document.apellidos(),
                document.fechaNacimiento(),
                true
        );
    }

    private Empleado findEmployee(UUID id) {
        return empleadoRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("No se encontró el empleado con id: " + id));
    }

    private void validateRoles(Set<Rol> roles) {
        if (roles == null || roles.isEmpty() || !EMPLOYEE_ROLES.containsAll(roles)) {
            throw new IllegalArgumentException("Solo se permiten los roles ADMINISTRADOR, VENDEDOR y ALMACENERO");
        }
    }

    private String normalizeAndValidateDocument(TipoDocumento tipoDocumento, String document) {
        if (tipoDocumento == null || !StringUtils.hasText(document)) {
            throw new IllegalArgumentException("El tipo y número de documento son obligatorios");
        }
        String normalized = document.trim();
        if (tipoDocumento == TipoDocumento.DNI && !normalized.matches("\\d{8}")) {
            throw new IllegalArgumentException("El DNI debe contener exactamente ocho dígitos");
        }
        if (tipoDocumento == TipoDocumento.CARNE_EXTRANJERIA
                && !normalized.matches("[A-Za-z0-9-]{5,30}")) {
            throw new IllegalArgumentException("El carné de extranjería no tiene un formato válido");
        }
        return normalized;
    }

    private String normalizeEmail(String email) {
        return normalizeRequired(email, "El correo electrónico es obligatorio")
                .toLowerCase(Locale.ROOT);
    }

    private void validatePassword(EmpleadoCreateRequest request) {
        if (request == null || !StringUtils.hasText(request.getPassword())) {
            throw new IllegalArgumentException("La contraseña es obligatoria");
        }
        if (request.getPassword().length() < 8 || request.getPassword().length() > 72) {
            throw new IllegalArgumentException("La contraseña debe tener entre 8 y 72 caracteres");
        }
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Las contraseñas no coinciden");
        }
    }

    private String normalizeRequired(String value, String message) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(message);
        }
        return value.trim();
    }

    private String normalizeOptional(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }

    private void requirePermission(Permiso permission) {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        boolean authorized = authentication != null
                && authentication.isAuthenticated()
                && authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals(permission.name()));
        if (!authorized) {
            throw new AccessDeniedException("No está autorizado para realizar esta operación");
        }
    }
}
