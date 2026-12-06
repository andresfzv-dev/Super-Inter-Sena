# Endpoints de la API – Super Inter

- **Evidencia:** GA7-220501096-AA5-EV02 – Testing de la API con Postman
- **Aprendiz:** Andrés Felipe Zambrano Velasquez – Ficha 3336098
- **Repositorio:** https://github.com/andresfzv-dev/Super-Inter-Sena

## URL base

```
http://localhost:8080
```

El backend se inicia con `./mvnw spring-boot:run` y necesita PostgreSQL activo.

## Resumen

| Método | Ruta | Acceso | Respuestas |
|---|---|---|---|
| POST | `/api/auth/registro` | Público | 201, 400, 409 |
| POST | `/api/auth/login` | Público | 200, 400, 401 |
| GET | `/api/auth/perfil` | Token | 200, 401 |
| GET | `/api/productos` | Público | 200 |
| GET | `/api/productos/{idProducto}` | Público | 200, 400, 404 |
| POST | `/api/productos` | Público | 201, 400, 404, 409 |
| PUT | `/api/productos/{idProducto}` | Público | 200, 400, 404, 409 |
| DELETE | `/api/productos/{idProducto}` | Público | 204, 400, 404, 409 |
| GET | `/api/categorias` | Público | 200 |

Un fallo interno, por ejemplo la base de datos apagada, responde 500 "Error interno" en cualquiera de ellos.

## Cómo obtener y enviar el token

1. Registrar un usuario con `POST /api/auth/registro`.
2. Iniciar sesión con `POST /api/auth/login` y copiar el campo `token` de la respuesta.
3. Enviar el token en la cabecera `Authorization` de cada petición protegida:

```
Authorization: Bearer <token>
```

El token es un JWT firmado con HS256. `expiraEn` indica sus segundos de vida: 3600 (60 minutos) con la configuración por defecto. Cuando vence, se inicia sesión de nuevo.

En Postman, la petición 6 de la colección guarda el token en la variable `{{token}}` y la petición 10 lo envía (pestaña Authorization, tipo Bearer Token).

## Formato de los errores

Las respuestas correctas con cuerpo usan `Content-Type: application/json`. Los errores usan `application/problem+json` (ProblemDetail), con los campos `status`, `title`, `detail` e `instance`. Los errores de validación agregan `errores`, con un mensaje por campo.

Las respuestas de autenticación de este documento salen de una ejecución real de la colección con Newman. Solo se cambiaron el correo generado, por `test-usuario@ejemplo.com`, y el token, por `<token>`.

---

## 1. Registro de usuario

`POST /api/auth/registro`

- **Acceso:** público
- **Cabeceras:** `Content-Type: application/json`

**Cuerpo**

```json
{
  "nombre": "Usuario de Prueba Postman",
  "correo": "test-usuario@ejemplo.com",
  "contrasena": "Clave-Segura-2026"
}
```

| Campo | Reglas |
|---|---|
| `nombre` | Obligatorio, máximo 100 caracteres |
| `correo` | Obligatorio, formato válido, máximo 150 caracteres. Se guarda en minúsculas y sin espacios al inicio ni al final |
| `contrasena` | Obligatoria, mínimo 8 caracteres y máximo 72 bytes en UTF-8 |

El usuario queda siempre con el rol `CAJERO`. Si el JSON trae un campo `rol`, se ignora.

**201 Created**

```json
{
  "mensaje": "Usuario registrado correctamente",
  "usuario": {
    "idUsuario": 73,
    "nombre": "Usuario de Prueba Postman",
    "correo": "test-usuario@ejemplo.com",
    "rol": "CAJERO"
  }
}
```

**400 Bad Request** – nombre vacío, correo sin formato válido y contraseña de 7 caracteres

```json
{
  "detail": "Uno o más campos tienen valores inválidos",
  "instance": "/api/auth/registro",
  "status": 400,
  "title": "Datos inválidos",
  "errores": {
    "nombre": "El nombre es obligatorio",
    "correo": "El correo no tiene un formato válido",
    "contrasena": "La contraseña debe tener al menos 8 caracteres"
  }
}
```

**400 Bad Request** – contraseña de más de 72 bytes (40 letras "ñ" son 80 bytes)

```json
{
  "detail": "Uno o más campos tienen valores inválidos",
  "instance": "/api/auth/registro",
  "status": 400,
  "title": "Datos inválidos",
  "errores": {
    "contrasena": "La contraseña no puede superar 72 bytes (las letras con tilde y la ñ ocupan 2)"
  }
}
```

**409 Conflict** – el correo ya está registrado, aunque se escriba en mayúsculas

```json
{
  "detail": "Ya existe un usuario registrado con el correo test-usuario@ejemplo.com",
  "instance": "/api/auth/registro",
  "status": 409,
  "title": "Conflicto con el estado actual"
}
```

---

## 2. Inicio de sesión

`POST /api/auth/login`

- **Acceso:** público
- **Cabeceras:** `Content-Type: application/json`

**Cuerpo**

```json
{
  "correo": "test-usuario@ejemplo.com",
  "contrasena": "Clave-Segura-2026"
}
```

**200 OK**

```json
{
  "mensaje": "Autenticación satisfactoria",
  "token": "<token>",
  "tipoToken": "Bearer",
  "expiraEn": 3600,
  "usuario": {
    "idUsuario": 73,
    "nombre": "Usuario de Prueba Postman",
    "correo": "test-usuario@ejemplo.com",
    "rol": "CAJERO"
  }
}
```

**400 Bad Request** – campos vacíos

```json
{
  "detail": "Uno o más campos tienen valores inválidos",
  "instance": "/api/auth/login",
  "status": 400,
  "title": "Datos inválidos",
  "errores": {
    "contrasena": "La contraseña es obligatoria",
    "correo": "El correo es obligatorio"
  }
}
```

**401 Unauthorized** – contraseña incorrecta o correo inexistente

La respuesta es la misma en los dos casos, para no revelar qué correos están registrados.

```json
{
  "detail": "Correo o contraseña incorrectos",
  "instance": "/api/auth/login",
  "status": 401,
  "title": "Error en la autenticación"
}
```

---

## 3. Perfil del usuario autenticado

`GET /api/auth/perfil`

- **Acceso:** requiere token
- **Cabeceras:** `Authorization: Bearer <token>`
- **Cuerpo:** no lleva

**200 OK**

```json
{
  "idUsuario": 73,
  "nombre": "Usuario de Prueba Postman",
  "correo": "test-usuario@ejemplo.com",
  "rol": "CAJERO"
}
```

**401 Unauthorized** – sin token. Incluye la cabecera `WWW-Authenticate: Bearer`

```json
{
  "detail": "Se requiere un token de acceso. Inicie sesión y envíelo en la cabecera Authorization: Bearer <token>",
  "instance": "/api/auth/perfil",
  "status": 401,
  "title": "No autenticado"
}
```

**401 Unauthorized** – token alterado o vencido. Incluye la cabecera `WWW-Authenticate: Bearer error="invalid_token"`

```json
{
  "detail": "El token de acceso no es válido o está vencido. Inicie sesión nuevamente",
  "instance": "/api/auth/perfil",
  "status": 401,
  "title": "No autenticado"
}
```

---

## Otras API del proyecto

En esta versión son **públicas**: no exigen token. Protegerlas queda pendiente para una evidencia futura. No hacen parte de las pruebas de AA5-EV02.

### Productos

| Método | Ruta | Descripción | Éxito | Errores |
|---|---|---|---|---|
| GET | `/api/productos` | Lista todos los productos | 200 | – |
| GET | `/api/productos/{idProducto}` | Consulta un producto | 200 | 400 id no numérico, 404 no existe |
| POST | `/api/productos` | Registra un producto | 201 y cabecera `Location` | 400 datos inválidos, 404 la categoría no existe, 409 código duplicado |
| PUT | `/api/productos/{idProducto}` | Actualiza un producto | 200 | 400 datos inválidos, 404 el producto o la categoría no existe, 409 código duplicado |
| DELETE | `/api/productos/{idProducto}` | Elimina un producto | 204 sin cuerpo | 400 id no numérico, 404 no existe, 409 tiene ventas o compras registradas |

Cuerpo de POST y PUT (`fechaVencimiento` es opcional):

```json
{
  "codigo": "7701234567890",
  "nombre": "Arroz Diana 1kg",
  "precio": 4500.00,
  "stock": 25,
  "fechaVencimiento": "2027-03-15",
  "idCategoria": 1
}
```

Producto en las respuestas:

```json
{
  "idProducto": 48,
  "codigo": "7701234567890",
  "nombre": "Arroz Diana 1kg",
  "precio": 4500.00,
  "stock": 25,
  "fechaVencimiento": "2027-03-15",
  "categoria": {
    "idCategoria": 1,
    "nombre": "Abarrotes"
  }
}
```

### Categorías

| Método | Ruta | Descripción | Éxito |
|---|---|---|---|
| GET | `/api/categorias` | Lista todas las categorías | 200 |

```json
[
  { "idCategoria": 1, "nombre": "Abarrotes" },
  { "idCategoria": 4, "nombre": "Aseo" },
  { "idCategoria": 3, "nombre": "Bebidas" },
  { "idCategoria": 5, "nombre": "Frutas y verduras" },
  { "idCategoria": 2, "nombre": "Lácteos" }
]
```

---

## Colección de Postman

- Colección: [`docs/postman/Super-Inter-Autenticacion.postman_collection.json`](docs/postman/Super-Inter-Autenticacion.postman_collection.json)
- Entorno: [`docs/postman/Super-Inter-Local.postman_environment.json`](docs/postman/Super-Inter-Local.postman_environment.json)
