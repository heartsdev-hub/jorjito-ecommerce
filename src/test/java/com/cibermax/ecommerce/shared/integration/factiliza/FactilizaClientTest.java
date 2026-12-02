package com.cibermax.ecommerce.shared.integration.factiliza;

import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;
import com.cibermax.ecommerce.shared.integration.factiliza.client.FactilizaClient;
import com.cibermax.ecommerce.shared.integration.factiliza.config.FactilizaProperties;
import com.cibermax.ecommerce.shared.integration.factiliza.exception.FactilizaNotConfiguredException;
import com.cibermax.ecommerce.shared.integration.factiliza.exception.FactilizaResponseException;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Duration;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class FactilizaClientTest {

    @Test
    void consultDni_mapsDataAndSendsBearerToken() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://factiliza.test/v1");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        FactilizaClient client = client(builder);

        server.expect(requestTo("http://factiliza.test/v1/dni/info/00123456"))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header(HttpHeaders.AUTHORIZATION, "Bearer test-token"))
                .andRespond(withSuccess("""
                        {
                          "status": 200,
                          "success": true,
                          "message": "Exito",
                          "data": {
                            "numero": "00123456",
                            "nombres": " JUAN ",
                            "apellido_paterno": "PEREZ",
                            "apellido_materno": " GARCIA ",
                            "fecha_nacimiento": "23/9/99"
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        FactilizaClient.FactilizaDocument result = client.consult(TipoDocumento.DNI, "00123456");

        assertThat(result.nombres()).isEqualTo("JUAN");
        assertThat(result.apellidos()).isEqualTo("PEREZ GARCIA");
        assertThat(result.numero()).isEqualTo("00123456");
        assertThat(result.fechaNacimiento()).isEqualTo(LocalDate.of(1999, 9, 23));
        server.verify();
    }

    @Test
    void consultCee_acceptsResponseWithoutSuccess() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://factiliza.test/v1");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        FactilizaClient client = client(builder);

        server.expect(requestTo("http://factiliza.test/v1/cee/info/001234567"))
                .andRespond(withSuccess("""
                        {
                          "status": 200,
                          "message": "Exito",
                          "data": {
                            "numero": "001234567",
                            "nombres": "MARIA",
                            "apellido_paterno": "GONZALEZ",
                            "apellido_materno": null,
                            "fecha_nacimiento": ""
                          }
                        }
                        """, MediaType.APPLICATION_JSON));

        FactilizaClient.FactilizaDocument result = client.consult(TipoDocumento.CARNE_EXTRANJERIA, "001234567");

        assertThat(result.apellidos()).isEqualTo("GONZALEZ");
        server.verify();
    }

    @Test
    void consult_rejectsFalseSuccessAndMismatchedNumber() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://factiliza.test/v1");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        FactilizaClient client = client(builder);

        server.expect(requestTo("http://factiliza.test/v1/dni/info/12345678"))
                .andRespond(withSuccess("{\"status\":200,\"success\":false,\"data\":null}", MediaType.APPLICATION_JSON));

        assertThatThrownBy(() -> client.consult(TipoDocumento.DNI, "12345678"))
                .isInstanceOf(FactilizaResponseException.class);

        server.verify();
    }

    @Test
    void consult_rejectsWhenTokenIsMissing() {
        FactilizaClient client = new FactilizaClient(
                RestClient.builder().baseUrl("http://factiliza.test/v1").build(),
                new FactilizaProperties("http://factiliza.test/v1", "", Duration.ofSeconds(1), Duration.ofSeconds(1))
        );

        assertThatThrownBy(() -> client.consult(TipoDocumento.DNI, "12345678"))
                .isInstanceOf(FactilizaNotConfiguredException.class);
    }

    private FactilizaClient client(RestClient.Builder builder) {
        return new FactilizaClient(
                builder.build(),
                new FactilizaProperties("http://factiliza.test/v1", "test-token", Duration.ofSeconds(1), Duration.ofSeconds(1))
        );
    }
}
