# Seguridad JWT

## Arquitectura implementada

La autenticación del panel administrativo utiliza JWT firmado con RSA-2048 y transportado mediante cookies `HttpOnly`. Spring Security Resource Server valida la firma, el emisor, la audiencia, la expiración, el tipo de token y la sesión asociada.

El flujo es:

1. `POST /login` autentica el correo y la contraseña mediante `DaoAuthenticationProvider`.
2. Se crea una sesión persistente y un Refresh Token opaco de 256 bits.
3. El Access Token JWT y el Refresh Token se escriben en cookies seguras.
4. Cada solicitud protegida valida el JWT y consulta el estado de la sesión.
5. `POST /auth/refresh` rota el Refresh Token dentro de una transacción.
6. Logout, cambio de contraseña, desactivación y revocación invalidan sesiones.

## Endpoints

| Método | Ruta | Acceso |
|---|---|---|
| GET | `/login` | Público |
| POST | `/login` | Público + CSRF |
| POST | `/auth/refresh` | Refresh Cookie + CSRF |
| POST | `/auth/logout` | Sesión actual + CSRF |
| POST | `/auth/logout-all` | Autenticado + CSRF |
| GET | `/auth/me` | Autenticado |
| GET | `/auth/sessions` | Autenticado |
| POST | `/auth/sessions/{id}/revoke` | Autenticado + CSRF |
| GET/POST | `/auth/change-password` | Autenticado + CSRF |

## Cookies

- `ACCESS_TOKEN`: JWT de corta duración, `HttpOnly`, `Path=/`.
- `REFRESH_TOKEN`: token opaco con hash SHA-256 persistido, `HttpOnly`, `Path=/auth`.
- En producción se debe usar `Secure=true` y HTTPS.
- No se almacenan tokens en `localStorage`, `sessionStorage`, HTML ni logs.

## Claves RSA

En desarrollo se permite una pareja efímera para no guardar secretos en el repositorio. En producción `JWT_ALLOW_EPHEMERAL_KEYS=false` y deben configurarse las rutas de una clave privada PKCS#8 y una clave pública X.509:

```bash
mkdir -p .secrets
openssl genrsa -out .secrets/jwt-private.pem 2048
openssl rsa -in .secrets/jwt-private.pem -pubout -out .secrets/jwt-public.pem
```

Configura `JWT_PRIVATE_KEY_PATH`, `JWT_PUBLIC_KEY_PATH` y `JWT_KEY_ID` mediante secretos del entorno. Nunca subas la clave privada al repositorio.

## Protección adicional

- CSRF permanece habilitado para los formularios y endpoints que modifican estado.
- Se aplican CSP, `X-Frame-Options`, Referrer-Policy y Cache-Control.
- El rate limit de login se almacena en Redis por cuenta e IP.
- Los eventos de seguridad se registran en `security_audit_events`.
- El acceso se controla mediante roles y permisos efectivos en `@PreAuthorize` y `SecurityFilterChain`.

## Pruebas

La prueba `AuthIntegrationTest` utiliza PostgreSQL y Redis de Testcontainers para validar login, cookies, `/auth/me`, logout e invalidación del Access Token. Su ejecución requiere Docker disponible.
