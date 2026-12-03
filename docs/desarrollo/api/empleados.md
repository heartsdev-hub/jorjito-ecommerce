# API y vista de Empleados

## Navegación

- [Índice de APIs](README.md)
- [Desarrollo](../README.md)
- [Documentación de seguridad](../../security/README.md)

## Detalle del empleado

La vista administrativa se encuentra en:

```text
GET /empleados/{id}
```

Requiere autenticación y la autoridad `EMPLEADO_LEER`.

La vista muestra, según el código actual:

- Nombre completo, correo y fotografía de perfil.
- Estado de la cuenta: activo o desactivado.
- Tipo y número de documento.
- Fecha de nacimiento y edad.
- Celular principal y secundario.
- Fecha de registro y última actualización.
- Roles asignados.
- Enlace para regresar al listado de empleados.

La vista de detalle es informativa y no modifica datos. La actualización de fotografía, estado y roles se realiza desde la vista de edición y sus acciones administrativas correspondientes.

## Respuesta de la vista

La plantilla Thymeleaf utilizada es:

```text
src/main/resources/templates/empleado/detalle.html
```

El modelo incluye `empleado`, `fotoPerfilUrl` y `rolesDisponibles`. La contraseña no forma parte de `EmpleadoResponse` ni se presenta en la vista.

## Endpoints relacionados

| Método | Ruta | Función |
|---|---|---|
| GET | `/empleados` | Listar empleados |
| GET | `/empleados/{id}` | Ver detalle |
| GET | `/empleados/{id}/editar` | Mostrar edición |
| POST | `/empleados/{id}/fotografia` | Actualizar fotografía |
| POST | `/empleados/{id}/activar` | Activar empleado |
| POST | `/empleados/{id}/desactivar` | Desactivar empleado |
| POST | `/empleados/{id}/roles` | Guardar roles |

Las operaciones POST utilizan CSRF y requieren las autoridades configuradas en `EmpleadoController`.

## Vista de edición

La ruta `GET /empleados/{id}/editar` presenta una interfaz interactiva para:

- Editar datos personales y teléfonos.
- Previsualizar una nueva fotografía antes de guardarla.
- Seleccionar varios roles mediante casillas de verificación.
- Activar o desactivar el acceso del empleado.
- Mostrar cambios pendientes antes de enviar el formulario principal.
