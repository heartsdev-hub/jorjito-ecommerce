package com.cibermax.ecommerce.shared.integration.factiliza.client;

import com.cibermax.ecommerce.modules.empleado.enums.TipoDocumento;
import com.cibermax.ecommerce.shared.integration.factiliza.config.FactilizaProperties;
import com.cibermax.ecommerce.shared.integration.factiliza.dto.FactilizaDocumentData;
import com.cibermax.ecommerce.shared.integration.factiliza.dto.FactilizaResponse;
import com.cibermax.ecommerce.shared.integration.factiliza.exception.FactilizaException;
import com.cibermax.ecommerce.shared.integration.factiliza.exception.FactilizaNotConfiguredException;
import com.cibermax.ecommerce.shared.integration.factiliza.exception.FactilizaRateLimitException;
import com.cibermax.ecommerce.shared.integration.factiliza.exception.FactilizaResponseException;
import com.cibermax.ecommerce.shared.integration.factiliza.exception.FactilizaUnauthorizedException;
import com.cibermax.ecommerce.shared.integration.factiliza.exception.FactilizaUnavailableException;
import org.springframework.http.converter.HttpMessageConversionException;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.util.Objects;
import java.time.LocalDate;
import java.time.DateTimeException;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class FactilizaClient {

    private final RestClient restClient;
    private final FactilizaProperties properties;

    public FactilizaClient(RestClient factilizaRestClient, FactilizaProperties properties) {
        this.restClient = factilizaRestClient;
        this.properties = properties;
    }

    public FactilizaDocument consult(TipoDocumento tipoDocumento, String numeroDocumento) {
        if (!StringUtils.hasText(properties.token())) {
            throw new FactilizaNotConfiguredException();
        }

        String document = normalizeAndValidate(tipoDocumento, numeroDocumento);
        String path = tipoDocumento == TipoDocumento.DNI
                ? "/dni/info/{document}"
                : "/cee/info/{document}";

        FactilizaResponse response;
        try {
            response = restClient.get()
                    .uri(path, document)
                    .header("Authorization", "Bearer " + properties.token())
                    .retrieve()
                    .body(FactilizaResponse.class);
        } catch (RestClientResponseException exception) {
            throw mapHttpError(exception.getStatusCode());
        } catch (HttpMessageConversionException exception) {
            throw new FactilizaResponseException("Factiliza devolvió una respuesta JSON inválida");
        } catch (ResourceAccessException exception) {
            throw new FactilizaUnavailableException(exception);
        } catch (RestClientException exception) {
            throw new FactilizaUnavailableException(exception);
        }

        return normalizeResponse(tipoDocumento, document, response);
    }

    private FactilizaDocument normalizeResponse(
            TipoDocumento tipoDocumento,
            String requestedDocument,
            FactilizaResponse response
    ) {
        if (response == null || !Objects.equals(response.status(), 200)) {
            throw new FactilizaResponseException("Factiliza devolvió una respuesta no exitosa");
        }
        if (Boolean.FALSE.equals(response.success())) {
            throw new FactilizaResponseException("Factiliza rechazó la consulta del documento");
        }
        FactilizaDocumentData data = response.data();
        if (data == null || !StringUtils.hasText(data.numero())) {
            throw new FactilizaResponseException("Factiliza no devolvió datos del documento");
        }
        if (!requestedDocument.equals(data.numero().trim())) {
            throw new FactilizaResponseException("El documento devuelto por Factiliza no coincide con el consultado");
        }
        if (!StringUtils.hasText(data.nombres())) {
            throw new FactilizaResponseException("Factiliza no devolvió los nombres del documento");
        }

        String surnames = Stream.of(data.apellidoPaterno(), data.apellidoMaterno())
                .filter(StringUtils::hasText)
                .map(String::trim)
                .collect(Collectors.joining(" "));
        LocalDate birthDate = parseBirthDate(data.fechaNacimiento());

        return new FactilizaDocument(
                tipoDocumento,
                data.numero().trim(),
                data.nombres().trim(),
                surnames,
                birthDate
        );
    }

    private LocalDate parseBirthDate(String value) {
        if (!StringUtils.hasText(value)) {
            return null;
        }

        String[] parts = value.trim().replace('-', '/').split("/");
        if (parts.length != 3) {
            throw new FactilizaResponseException("Factiliza devolvió una fecha de nacimiento inválida");
        }

        try {
            boolean yearFirst = parts[0].length() == 4;
            int year = Integer.parseInt(yearFirst ? parts[0] : parts[2]);
            int month = Integer.parseInt(yearFirst ? parts[1] : parts[1]);
            int day = Integer.parseInt(yearFirst ? parts[2] : parts[0]);
            if (!yearFirst && parts[2].length() == 2) {
                year += year <= 30 ? 2000 : 1900;
            }
            return LocalDate.of(year, month, day);
        } catch (NumberFormatException | DateTimeException exception) {
            throw new FactilizaResponseException("Factiliza devolvió una fecha de nacimiento inválida");
        }
    }

    private String normalizeAndValidate(TipoDocumento tipoDocumento, String numeroDocumento) {
        if (tipoDocumento == null || !StringUtils.hasText(numeroDocumento)) {
            throw new FactilizaResponseException("El tipo y número de documento son obligatorios");
        }

        String document = numeroDocumento.trim();
        if (tipoDocumento == TipoDocumento.DNI && !document.matches("\\d{8}")) {
            throw new FactilizaResponseException("El DNI debe contener exactamente ocho dígitos");
        }
        if (tipoDocumento == TipoDocumento.CARNE_EXTRANJERIA
                && !document.matches("[A-Za-z0-9-]{5,30}")) {
            throw new FactilizaResponseException("El carné de extranjería no tiene un formato válido");
        }
        return document;
    }

    private FactilizaException mapHttpError(HttpStatusCode statusCode) {
        if (statusCode.value() == 401 || statusCode.value() == 403) {
            return new FactilizaUnauthorizedException();
        }
        if (statusCode.value() == 429) {
            return new FactilizaRateLimitException();
        }
        return new FactilizaResponseException("Factiliza rechazó la consulta con estado HTTP " + statusCode.value());
    }

    public record FactilizaDocument(
            TipoDocumento tipoDocumento,
            String numero,
            String nombres,
            String apellidos,
            LocalDate fechaNacimiento
    ) {
    }
}
