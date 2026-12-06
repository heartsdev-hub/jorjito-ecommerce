# API de Marcas

[Volver al índice de APIs](README.md) · [Desarrollo](../README.md) · [README principal](../../../README.md)

## Alcance implementado

Actualmente el módulo permite registrar, listar y actualizar marcas. No se ha implementado eliminación física.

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

Obtiene todas las marcas ordenadas alfabéticamente por nombre. El resultado se almacena en Redis y se invalida automáticamente cuando se registra o actualiza una marca.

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

El listado está disponible en `/marcas`. Incluye búsqueda por nombre, acceso al formulario de registro y la acción de edición.

## PUT `/api/v1/marcas/{id}`

Actualiza el nombre de una marca existente. Conserva el UUID y las fechas de auditoría; `updatedAt` se actualiza mediante la auditoría de la entidad.

### Autorización

Requiere la autoridad `MARCA_ACTUALIZAR`.

### Parámetros

| Parámetro | Tipo | Obligatorio | Descripción |
|---|---|---:|---|
| `id` | UUID | Sí | Identificador de la marca que se actualizará. |

### Request

```json
{
  "nombre": "Logitech G"
}
```

Reglas:

- `nombre` es obligatorio.
- `nombre` no puede superar 100 caracteres.
- Los espacios al inicio y al final se recortan.
- No se puede usar el nombre de otra marca, aunque cambien las mayúsculas.

### Respuesta `200 OK`

```json
{
  "success": true,
  "message": "Marca actualizada correctamente",
  "data": {
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "nombre": "Logitech G",
    "createdAt": "2026-12-04T10:30:00Z",
    "updatedAt": "2026-12-05T09:15:00Z"
  },
  "timestamp": "2026-12-05T09:15:00Z"
}
```

### Errores

| Código | Situación |
|---|---|
| `400` | El nombre está vacío o supera 100 caracteres. |
| `401` | No existe una autenticación válida. |
| `403` | La autenticación no tiene `MARCA_ACTUALIZAR`. |
| `404` | No existe una marca con el UUID indicado. |
| `409` | Ya existe otra marca con el nombre indicado. |

### Formulario administrativo

- `GET /marcas/{id}/editar`: muestra el formulario de edición.
- `POST /marcas/{id}`: procesa la actualización y redirige a `/marcas` cuando finaliza correctamente.

## Swagger y OpenAPI

- [Swagger UI](http://localhost:8989/swagger-ui.html)
- [OpenAPI JSON](http://localhost:8989/v3/api-docs)
