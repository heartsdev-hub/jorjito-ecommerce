package com.cibermax.ecommerce.modules.auth.integration;

import com.cibermax.ecommerce.config.TestContainersConfig;
import com.cibermax.ecommerce.modules.auth.repository.AuthSessionRepository;
import com.cibermax.ecommerce.modules.empleado.entity.Empleado;
import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;
import com.cibermax.ecommerce.modules.empleado.repository.EmpleadoRepository;
import com.cibermax.ecommerce.modules.usuario.entity.Usuario;
import com.cibermax.ecommerce.modules.usuario.enums.Rol;
import com.cibermax.ecommerce.modules.usuario.repository.UsuarioRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestContainersConfig.class)
class AuthIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private AuthSessionRepository authSessionRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        authSessionRepository.deleteAll();
        empleadoRepository.deleteAll();
        usuarioRepository.deleteAll();
    }

    @Test
    void loginIssuesHttpOnlyCookiesAndAllowsAuthenticatedRequest() throws Exception {
        saveEmployee();

        MvcResult login = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "admin@tiendajack.com")
                        .param("password", "Secreta123"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/admin/menu"))
                .andReturn();

        var accessCookie = login.getResponse().getCookie("ACCESS_TOKEN");
        var refreshCookie = login.getResponse().getCookie("REFRESH_TOKEN");
        assertThat(accessCookie).isNotNull();
        assertThat(refreshCookie).isNotNull();
        assertThat(accessCookie.isHttpOnly()).isTrue();
        assertThat(refreshCookie.isHttpOnly()).isTrue();

        mockMvc.perform(get("/auth/me").cookie(accessCookie))
                .andExpect(status().isOk());
    }

    @Test
    void invalidCredentialsDoNotCreateSession() throws Exception {
        saveEmployee();

        mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "admin@tiendajack.com")
                        .param("password", "incorrecta"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/login?error=true"));

        assertThat(authSessionRepository.count()).isZero();
    }

    @Test
    void logoutRevokesSessionAndOldAccessTokenIsRejected() throws Exception {
        saveEmployee();
        MvcResult login = mockMvc.perform(post("/login")
                        .with(csrf())
                        .param("email", "admin@tiendajack.com")
                        .param("password", "Secreta123"))
                .andExpect(status().is3xxRedirection())
                .andReturn();
        var accessCookie = login.getResponse().getCookie("ACCESS_TOKEN");
        var refreshCookie = login.getResponse().getCookie("REFRESH_TOKEN");

        mockMvc.perform(post("/auth/logout")
                        .with(csrf())
                        .cookie(accessCookie, refreshCookie))
                .andExpect(status().is3xxRedirection());

        mockMvc.perform(get("/auth/me").cookie(accessCookie))
                .andExpect(status().isUnauthorized());
    }

    private Empleado saveEmployee() {
        Usuario user = new Usuario();
        user.setEmail("admin@tiendajack.com");
        user.setPassword(passwordEncoder.encode("Secreta123"));
        user.setRoles(Set.of(Rol.ADMINISTRADOR));
        user.setActive(true);
        Usuario savedUser = usuarioRepository.saveAndFlush(user);

        Empleado employee = new Empleado();
        employee.setUsuario(savedUser);
        employee.setNombres("Admin");
        employee.setApellidos("Tienda Jack");
        employee.setTipoDocumento(TipoDocumento.DNI);
        employee.setNumeroDocumento("12345678");
        employee.setFechaNacimiento(LocalDate.of(1990, 1, 1));
        employee.setCelularPrincipal("999999999");
        return empleadoRepository.saveAndFlush(employee);
    }
}
