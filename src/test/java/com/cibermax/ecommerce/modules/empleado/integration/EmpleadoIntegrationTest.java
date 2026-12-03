package com.cibermax.ecommerce.modules.empleado.integration;

import com.cibermax.ecommerce.config.TestContainersConfig;
import com.cibermax.ecommerce.modules.empleado.entity.Empleado;
import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;
import com.cibermax.ecommerce.modules.empleado.repository.EmpleadoRepository;
import com.cibermax.ecommerce.modules.usuario.entity.Usuario;
import com.cibermax.ecommerce.modules.usuario.enums.Rol;
import com.cibermax.ecommerce.modules.usuario.repository.UsuarioRepository;
import com.cibermax.ecommerce.shared.integration.factiliza.client.FactilizaClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.security.test.context.support.WithMockUser;

import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;
import static org.hamcrest.Matchers.containsString;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestContainersConfig.class)
@WithMockUser(authorities = {
        "EMPLEADO_CREAR",
        "EMPLEADO_LISTAR",
        "EMPLEADO_LEER",
        "EMPLEADO_ACTUALIZAR",
        "EMPLEADO_DESACTIVAR",
        "EMPLEADO_CONSULTAR_DOCUMENTO"
})
class EmpleadoIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EmpleadoRepository empleadoRepository;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @MockitoBean
    private FactilizaClient factilizaClient;

    @BeforeEach
    @AfterEach
    void cleanDatabase() {
        empleadoRepository.deleteAll();
        empleadoRepository.flush();
        usuarioRepository.deleteAll();
        usuarioRepository.flush();
    }

    @Test
    void createFromForm_persistsEmployeeAndRelatedUser() throws Exception {
        mockMvc.perform(multipart("/empleados")
                        .with(csrf())
                        .param("email", "empleado@ejemplo.com")
                        .param("password", "Secreta123")
                        .param("confirmPassword", "Secreta123")
                        .param("roles", "VENDEDOR")
                        .param("tipoDocumento", "DNI")
                        .param("numeroDocumento", "12345678")
                        .param("nombres", "Juan Carlos")
                        .param("apellidos", "Pérez García")
                        .param("fechaNacimiento", "1990-01-01")
                        .param("celularPrincipal", "999999999")
                        .param("active", "true"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/empleados"));

        assertThat(empleadoRepository.count()).isEqualTo(1);
        assertThat(usuarioRepository.count()).isEqualTo(1);
        Empleado employee = empleadoRepository.findAll().get(0);
        Usuario user = employee.getUsuario();
        assertThat(user.getEmail()).isEqualTo("empleado@ejemplo.com");
        assertThat(user.getPassword()).startsWith("$2");
        assertThat(user.getRoles()).containsExactly(Rol.VENDEDOR);
        assertThat(employee.getEdad()).isEqualTo(35);
    }

    @Test
    void list_returnsPersistedEmployeeWithoutPassword() throws Exception {
        saveEmployee();

        mockMvc.perform(get("/api/v1/empleados"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content.length()").value(1))
                .andExpect(jsonPath("$.data.content[0].email").value("empleado@ejemplo.com"))
                .andExpect(jsonPath("$.data.content[0].password").doesNotExist());
    }

    @Test
    void detailView_returnsEmployeeInformationAndNavigationModel() throws Exception {
        Empleado employee = saveEmployee();

        mockMvc.perform(get("/empleados/{id}", employee.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("empleado/detalle"))
                .andExpect(model().attributeExists("empleado"))
                .andExpect(model().attributeExists("rolesDisponibles"))
                .andExpect(model().attribute("fotoPerfilUrl", (Object) null));
    }

    @Test
    void editView_returnsInteractiveEditContext() throws Exception {
        Empleado employee = saveEmployee();

        mockMvc.perform(get("/empleados/{id}/editar", employee.getId()))
                .andExpect(status().isOk())
                .andExpect(view().name("empleado/editar"))
                .andExpect(model().attributeExists("empleado"))
                .andExpect(model().attributeExists("tiposDocumento"))
                .andExpect(model().attributeExists("rolesDisponibles"))
                .andExpect(model().attribute("empleadoActivo", true))
                .andExpect(model().attribute("rolesActuales", Set.of(Rol.VENDEDOR)))
                .andExpect(content().string(containsString("value=\"1990-01-01\"")));
    }

    @Test
    void update_rejectsMissingRequiredFieldsWithFieldErrors() throws Exception {
        mockMvc.perform(put("/api/v1/empleados/{id}", java.util.UUID.randomUUID())
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fields.nombres").value("Los nombres son obligatorios"))
                .andExpect(jsonPath("$.fields.apellidos").value("Los apellidos son obligatorios"))
                .andExpect(jsonPath("$.fields.tipoDocumento").value("El tipo de documento es obligatorio"))
                .andExpect(jsonPath("$.fields.fechaNacimiento").value("La fecha de nacimiento es obligatoria"));
    }

    @Test
    void consultDocument_usesNormalizedFactilizaResponse() throws Exception {
        when(factilizaClient.consult(eq(TipoDocumento.DNI), eq("12345678")))
                .thenReturn(new FactilizaClient.FactilizaDocument(
                        TipoDocumento.DNI, "12345678", "JUAN", "PEREZ GARCIA",
                        java.time.LocalDate.of(1990, 1, 15)
                ));

        mockMvc.perform(get("/api/v1/empleados/documentos/DNI/12345678"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.numero").value("12345678"))
                .andExpect(jsonPath("$.data.nombres").value("JUAN"))
                .andExpect(jsonPath("$.data.apellidos").value("PEREZ GARCIA"))
                .andExpect(jsonPath("$.data.fechaNacimiento").value("1990-01-15"))
                .andExpect(jsonPath("$.data.verificadoPorFactiliza").value(true));
    }

    @Test
    void createFromForm_rejectsDifferentPasswords() throws Exception {
        mockMvc.perform(multipart("/empleados")
                        .with(csrf())
                        .param("email", "empleado@ejemplo.com")
                        .param("password", "Secreta123")
                        .param("confirmPassword", "Diferente123")
                        .param("roles", "VENDEDOR")
                        .param("tipoDocumento", "DNI")
                        .param("numeroDocumento", "12345678")
                        .param("nombres", "Juan")
                        .param("apellidos", "Pérez")
                        .param("fechaNacimiento", "1990-01-01")
                        .param("celularPrincipal", "999999999"))
                .andExpect(status().isOk());

        assertThat(usuarioRepository.count()).isZero();
        assertThat(empleadoRepository.count()).isZero();
    }

    @Test
    void createFromForm_returnsFieldValidationErrorsWithoutCallingService() throws Exception {
        mockMvc.perform(multipart("/empleados")
                        .with(csrf())
                        .param("email", "empleado@ejemplo.com")
                        .param("password", "Secreta123")
                        .param("confirmPassword", "Secreta123"))
                .andExpect(status().isOk())
                .andExpect(view().name("empleado/crear"))
                .andExpect(model().attributeHasFieldErrors(
                        "empleado",
                        "roles",
                        "tipoDocumento",
                        "numeroDocumento",
                        "nombres",
                        "apellidos",
                        "fechaNacimiento",
                        "celularPrincipal"
                ));

        assertThat(usuarioRepository.count()).isZero();
        assertThat(empleadoRepository.count()).isZero();
    }

    private Empleado saveEmployee() {
        Usuario user = new Usuario();
        user.setEmail("empleado@ejemplo.com");
        user.setPassword("$2a$10$abcdefghijklmnopqrstuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuuu");
        user.setRoles(Set.of(Rol.VENDEDOR));
        Usuario savedUser = usuarioRepository.saveAndFlush(user);

        Empleado employee = new Empleado();
        employee.setUsuario(savedUser);
        employee.setNombres("Juan");
        employee.setApellidos("Pérez");
        employee.setTipoDocumento(TipoDocumento.DNI);
        employee.setNumeroDocumento("12345678");
        employee.setFechaNacimiento(java.time.LocalDate.of(1990, 1, 1));
        employee.setCelularPrincipal("999999999");
        return empleadoRepository.saveAndFlush(employee);
    }
}
