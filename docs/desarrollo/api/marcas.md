# API de Marcas

[Volver al índice de APIs](README.md) · [Desarrollo](../README.md) · [README principal](../../../README.md)

## Alcance implementado

Actualmente el módulo permite registrar y listar marcas. No se han implementado endpoints de detalle, actualización ni eliminación.

## POST `/api/v1/marcas`

Registra una marca con nombre único. El nombre se recorta antes de persistirse y la comparación de duplicados no distingue mayúsculas y minúsculas.

### Autorización

Requiere la autoridad `MARCA_CREAR`. El rol `ADMINISTRADOR` recibe esta autoridad mediante el enum de permisos.

### Request

```json
{
  "nombre": "Logitech"
}
```

Reglas:

- `nombre` es obligatorio.
- `nombre` no puede superar 100 caracteres.
- No se aceptan dos marcas con el mismo nombre, aunque cambien las mayúsculas.

### Respuesta `201 Created`

```json
{
  "success": true,
  "message": "Marca creada correctamente",
  "data": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "nombre": "Logitech",
    "createdAt": "2026-12-04T10:30:00Z",
    "updatedAt": "2026-12-04T10:30:00Z"
  },
  "timestamp": "2026-12-04T10:30:00Z"
}
```

### Errores

| Código | Situación |
|---|---|
| `400` | El nombre está vacío o supera 100 caracteres. |
| `401` | No existe una autenticación válida. |
| `403` | La autenticación no tiene `MARCA_CREAR`. |
| `409` | Ya existe una marca con el nombre indicado. |

## Formulario administrativo

El formulario visual está disponible en `/marcas/nuevo` para usuarios con `MARCA_CREAR` y envía el registro mediante `POST /marcas`. Después de guardar, redirige al listado `/marcas`.

## GET `/api/v1/marcas`

Obtiene todas las marcas ordenadas alfabéticamente por nombre. El resultado se almacena en Redis y se invalida automáticamente cuando se registra una nueva marca.

### Autorización

Requiere la autoridad `MARCA_LISTAR`.

### Respuesta `200 OK`

```json
{
  "success": true,
  "message": "Marcas obtenidas correctamente",
  "data": [
    {
      "id": "550e8400-e29b-41d4-a716-446655440000",
      "nombre": "Kingston",
      "createdAt": "2026-12-04T10:30:00Z",
      "updatedAt": "2026-12-04T10:30:00Z"
    }
  ],
  "timestamp": "2026-12-04T10:30:00Z"
}
```

Si no existen marcas, `data` devuelve una lista vacía.

## Vista administrativa

El listado está disponible en `/marcas`. Incluye búsqueda por nombre y acceso directo al formulario de registro. No incluye acciones de edición ni eliminación porque esas operaciones todavía no forman parte del alcance implementado.

## Swagger y OpenAPI

- [Swagger UI](http://localhost:8989/swagger-ui.html)
- [OpenAPI JSON](http://localhost:8989/v3/api-docs)
