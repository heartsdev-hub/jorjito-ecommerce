package com.cibermax.ecommerce.modules.empleado.service;

import com.cibermax.ecommerce.modules.empleado.dto.request.EmpleadoCreateRequest;
import com.cibermax.ecommerce.modules.empleado.dto.response.EmpleadoResponse;
import com.cibermax.ecommerce.modules.empleado.entity.Empleado;
import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;
import com.cibermax.ecommerce.modules.empleado.mapper.EmpleadoMapper;
import com.cibermax.ecommerce.modules.empleado.repository.EmpleadoRepository;
import com.cibermax.ecommerce.modules.usuario.entity.Usuario;
import com.cibermax.ecommerce.modules.usuario.enums.Rol;
import com.cibermax.ecommerce.modules.usuario.repository.UsuarioRepository;
import com.cibermax.ecommerce.shared.integration.factiliza.client.FactilizaClient;
import com.cibermax.ecommerce.shared.storage.ProfilePhotoStorage;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDate;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmpleadoServiceTest {

    @Mock
    private EmpleadoRepository empleadoRepository;

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private EmpleadoMapper empleadoMapper;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private FactilizaClient factilizaClient;

    @Mock
    private ProfilePhotoStorage profilePhotoStorage;

    @InjectMocks
    private EmpleadoService empleadoService;

    @AfterEach
    void clearContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void create_createsUserAndEmployeeInSameServiceTransaction() {
        authorize("EMPLEADO_CREAR");
        EmpleadoCreateRequest request = validRequest();
        Empleado employee = new Empleado();
        EmpleadoResponse response = new EmpleadoResponse(
                UUID.randomUUID(), UUID.randomUUID(), request.getEmail(), request.getNombres(),
                request.getApellidos(), TipoDocumento.DNI, request.getNumeroDocumento(),
                request.getFechaNacimiento(), 30, request.getCelularPrincipal(), null, null,
                true, Set.of(Rol.VENDEDOR), null, null
        );

        when(usuarioRepository.existsByEmailIgnoreCase("empleado@ejemplo.com")).thenReturn(false);
        when(empleadoRepository.existsByTipoDocumentoAndNumeroDocumento(TipoDocumento.DNI, "12345678"))
                .thenReturn(false);
        when(passwordEncoder.encode("Secreta123")).thenReturn("$2a$hashed");
        when(usuarioRepository.saveAndFlush(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(empleadoMapper.toEntity(request)).thenReturn(employee);
        when(empleadoRepository.saveAndFlush(employee)).thenReturn(employee);
        when(empleadoMapper.toResponse(employee)).thenReturn(response);

        EmpleadoResponse result = empleadoService.create(request, null);

        assertThat(result).isEqualTo(response);
        Usuario persistedUser = employee.getUsuario();
        assertThat(persistedUser.getEmail()).isEqualTo("empleado@ejemplo.com");
        assertThat(persistedUser.getPassword()).isEqualTo("$2a$hashed");
        assertThat(persistedUser.getGoogleId()).isNull();
        assertThat(persistedUser.getEmailVerified()).isFalse();
        assertThat(persistedUser.getRoles()).containsExactly(Rol.VENDEDOR);
        verify(passwordEncoder).encode("Secreta123");
    }

    @Test
    void create_rejectsClientRole() {
        authorize("EMPLEADO_CREAR");
        EmpleadoCreateRequest request = validRequest();
        request.setRoles(Set.of(Rol.CLIENTE));

        assertThatThrownBy(() -> empleadoService.create(request, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Solo se permiten");
    }

    @Test
    void create_rejectsDuplicateEmail() {
        authorize("EMPLEADO_CREAR");
        EmpleadoCreateRequest request = validRequest();
        when(usuarioRepository.existsByEmailIgnoreCase("empleado@ejemplo.com")).thenReturn(true);

        assertThatThrownBy(() -> empleadoService.create(request, null))
                .isInstanceOf(com.cibermax.ecommerce.shared.exception.DuplicateResourceException.class);
    }

    @Test
    void create_rejectsDifferentPasswordsBeforePersistence() {
        authorize("EMPLEADO_CREAR");
        EmpleadoCreateRequest request = validRequest();
        request.setConfirmPassword("OtraClave123");

        assertThatThrownBy(() -> empleadoService.create(request, null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Las contraseñas no coinciden");

        org.mockito.Mockito.verifyNoInteractions(usuarioRepository, empleadoRepository, passwordEncoder);
    }

    @Test
    void create_isAvailableWithoutAuthenticationForPublicRegistration() {
        EmpleadoCreateRequest request = validRequest();
        Empleado employee = new Empleado();

        when(usuarioRepository.existsByEmailIgnoreCase("empleado@ejemplo.com")).thenReturn(false);
        when(empleadoRepository.existsByTipoDocumentoAndNumeroDocumento(TipoDocumento.DNI, "12345678"))
                .thenReturn(false);
        when(passwordEncoder.encode("Secreta123")).thenReturn("$2a$hashed");
        when(usuarioRepository.saveAndFlush(any(Usuario.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(empleadoMapper.toEntity(request)).thenReturn(employee);
        when(empleadoRepository.saveAndFlush(employee)).thenReturn(employee);

        assertThat(empleadoService.create(request, null)).isNull();
    }

    @Test
    void findByIdForPublicView_returnsMappedEmployeeDetail() {
        UUID employeeId = UUID.randomUUID();
        Empleado employee = new Empleado();
        EmpleadoResponse response = new EmpleadoResponse(
                employeeId, UUID.randomUUID(), "empleado@ejemplo.com", "Juan", "Pérez",
                TipoDocumento.DNI, "12345678", LocalDate.of(1990, 1, 1), 35,
                "999999999", null, null, true, Set.of(Rol.VENDEDOR), null, null
        );

        when(empleadoRepository.findById(employeeId)).thenReturn(Optional.of(employee));
        when(empleadoMapper.toResponse(employee)).thenReturn(response);

        assertThat(empleadoService.findByIdForPublicView(employeeId)).isEqualTo(response);
        verify(empleadoMapper).toResponse(employee);
    }

    private EmpleadoCreateRequest validRequest() {
        EmpleadoCreateRequest request = new EmpleadoCreateRequest();
        request.setEmail("empleado@ejemplo.com");
        request.setPassword("Secreta123");
        request.setConfirmPassword("Secreta123");
        request.setRoles(Set.of(Rol.VENDEDOR));
        request.setTipoDocumento(TipoDocumento.DNI);
        request.setNumeroDocumento("12345678");
        request.setNombres("Juan Carlos");
        request.setApellidos("Pérez García");
        request.setFechaNacimiento(LocalDate.of(1990, 1, 1));
        request.setCelularPrincipal("999999999");
        request.setActive(true);
        return request;
    }

    private void authorize(String authority) {
        SecurityContextHolder.getContext().setAuthentication(new TestingAuthenticationToken(
                "admin", "n/a", new SimpleGrantedAuthority(authority)
        ));
    }
}
