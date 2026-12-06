# Endpoints de la API – Super Inter

- **Evidencia:** GA7-220501096-AA5-EV03 – Diseño y desarrollo de servicios web (proyecto)
- **Aprendiz:** Andrés Felipe Zambrano Velasquez – Ficha 3336098
- **Repositorio:** https://github.com/andresfzv-dev/Super-Inter-Sena

## URL base

```
http://localhost:8080
```

El backend se inicia con `./mvnw spring-boot:run` y necesita PostgreSQL activo.

## Documentación interactiva

Con el backend en ejecución:

- Swagger UI: http://localhost:8080/swagger-ui.html
- Especificación OpenAPI: http://localhost:8080/v3/api-docs (copia en [`docs/api/openapi.json`](docs/api/openapi.json))

## Resumen

| Método | Ruta | Roles | Respuestas |
|---|---|---|---|
| POST | `/api/auth/registro` | Público | 201, 400, 409 |
| POST | `/api/auth/login` | Público | 200, 400, 401 |
| GET | `/api/auth/perfil` | Todos | 200, 401 |
| GET | `/api/categorias` | Todos | 200, 401 |
| GET | `/api/productos` | Todos | 200, 401 |
| GET | `/api/productos/{idProducto}` | Todos | 200, 400, 401, 404 |
| POST | `/api/productos` | Administrador, Auxiliar | 201, 400, 401, 403, 404, 409 |
| PUT | `/api/productos/{idProducto}` | Administrador, Auxiliar | 200, 400, 401, 403, 404, 409 |
| DELETE | `/api/productos/{idProducto}` | Administrador, Auxiliar | 204, 400, 401, 403, 404, 409 |
| GET | `/api/productos/{idProducto}/historial` | Administrador, Gerente, Auxiliar | 200, 400, 401, 403, 404 |
| GET | `/api/proveedores?nombre=` | Administrador, Gerente, Compras | 200, 401, 403 |
| GET | `/api/proveedores/{idProveedor}` | Administrador, Gerente, Compras | 200, 400, 401, 403, 404 |
| POST | `/api/proveedores` | Administrador, Compras | 201, 400, 401, 403, 409 |
| PUT | `/api/proveedores/{idProveedor}` | Administrador, Compras | 200, 400, 401, 403, 404, 409 |
| DELETE | `/api/proveedores/{idProveedor}` | Administrador, Compras | 204, 400, 401, 403, 404, 409 |
| POST | `/api/compras` | Administrador, Auxiliar, Compras | 201, 400, 401, 403, 404, 409 |
| GET | `/api/compras?desde=&hasta=&idProveedor=` | Administrador, Gerente, Auxiliar, Compras | 200, 400, 401, 403 |
| GET | `/api/compras/{idCompra}` | Administrador, Gerente, Auxiliar, Compras | 200, 400, 401, 403, 404 |
| POST | `/api/ventas` | Administrador, Cajero | 201, 400, 401, 403, 404, 409 |
| GET | `/api/ventas?desde=&hasta=&estado=` | Administrador, Gerente, Cajero | 200, 400, 401, 403 |
| GET | `/api/ventas/{idVenta}` | Administrador, Gerente, Cajero | 200, 400, 401, 403, 404 |
| POST | `/api/ventas/{idVenta}/anulacion` | Administrador | 200, 400, 401, 403, 404, 409 |
| GET | `/api/reportes/ventas-diarias?fecha=` | Administrador, Gerente | 200, 400, 401, 403 |
| GET | `/api/reportes/stock-bajo?umbral=` | Administrador, Gerente, Auxiliar | 200, 400, 401, 403 |
| GET | `/api/reportes/proximos-a-vencer?dias=` | Administrador, Gerente, Auxiliar | 200, 400, 401, 403 |
| GET | `/api/usuarios` | Administrador | 200, 401, 403 |
| GET | `/api/usuarios/{idUsuario}` | Administrador | 200, 400, 401, 403, 404 |
| PATCH | `/api/usuarios/{idUsuario}/rol` | Administrador | 200, 400, 401, 403, 404, 409 |

"Auxiliar" es el rol `AUXILIAR_INVENTARIOS`. "Todos" significa cualquier usuario con token. Una ruta de `/api` que no esté en la tabla responde 403 a cualquier rol.

Un fallo interno, por ejemplo la base de datos apagada, responde 500 "Error interno" en cualquiera de ellos.

## Cómo obtener y enviar el token

1. Registrar un usuario con `POST /api/auth/registro`.
2. Iniciar sesión con `POST /api/auth/login` y copiar el campo `token` de la respuesta.
3. Enviar el token en la cabecera `Authorization` de cada petición protegida:

```
Authorization: Bearer <token>
```

El token es un JWT firmado con HS256. `expiraEn` indica sus segundos de vida: 3600 (60 minutos) con la configuración por defecto. Cuando vence, se inicia sesión de nuevo.

El token conserva el rol que tenía el usuario al iniciar sesión. Si el administrador le cambia el rol, debe iniciar sesión de nuevo.

En Postman, la petición 6 de la colección de autenticación guarda el token en la variable `{{token}}` y la petición 10 lo envía (pestaña Authorization, tipo Bearer Token).

## Formato de los errores

Las respuestas correctas con cuerpo usan `Content-Type: application/json`. Los errores usan `application/problem+json` (ProblemDetail), con los campos `status`, `title`, `detail` e `instance`. Los errores de validación agregan `errores`, con un mensaje por campo.

Todos los servicios protegidos responden 401 sin un token válido (ver la sección 3) y 403 si el rol no tiene permiso:

```json
{
  "detail": "Su rol no tiene permiso para realizar esta operación",
  "instance": "/api/proveedores",
  "status": 403,
  "title": "Acceso denegado"
}
```

Los ejemplos de este documento salen de ejecuciones reales de las colecciones con Newman. Solo se cambiaron los datos generados (códigos, nombres, correos e ids) y el token, por `<token>`.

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

## 4. Productos y categorías

RF-01, RF-04 y regla de negocio 1 (código único).

Cuerpo de `POST /api/productos` y `PUT /api/productos/{idProducto}` (`fechaVencimiento` es opcional):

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

**201 Created** (con cabecera `Location`) o **200 OK**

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

- **404:** el producto o la categoría no existe.
- **409:** código repetido o, al eliminar, el producto tiene ventas o compras.

`GET /api/categorias` responde una lista de `{ "idCategoria": 1, "nombre": "Abarrotes" }`.

### Historial de un producto

`GET /api/productos/{idProducto}/historial` (RF-05, RF-26). Del movimiento más antiguo al más reciente; `referencia` es el id de la compra o de la venta. `COMPRA` y `ANULACION` suman al stock y `VENTA` resta.

```json
[
  { "tipo": "COMPRA", "fecha": "2026-12-06", "cantidad": 10, "precio": 3200.00, "referencia": 3 },
  { "tipo": "VENTA", "fecha": "2026-12-06", "cantidad": 4, "precio": 4500.00, "referencia": 3 },
  { "tipo": "ANULACION", "fecha": "2026-12-06", "cantidad": 4, "precio": 4500.00, "referencia": 3 }
]
```

No incluye el stock inicial ni las ediciones manuales del stock. En un mismo día se listan primero las compras, luego las ventas y al final las anulaciones, porque las compras y las ventas solo guardan la fecha.

---

## 5. Proveedores

RF-15. Cuerpo de `POST /api/proveedores` y `PUT /api/proveedores/{idProveedor}` (solo `nombre` es obligatorio):

```json
{
  "nombre": "Distribuidora Andina",
  "contacto": "María Peña",
  "telefono": "604 555 0101",
  "correo": "pedidos@ejemplo.com"
}
```

**201 Created** (con cabecera `Location`) o **200 OK**

```json
{
  "idProveedor": 5,
  "nombre": "Distribuidora Andina",
  "contacto": "María Peña",
  "telefono": "604 555 0101",
  "correo": "pedidos@ejemplo.com"
}
```

- **409:** nombre repetido, sin distinguir mayúsculas, o, al eliminar, el proveedor tiene compras.

---

## 6. Compras (entrada de mercancía)

RF-14, RF-02 y RF-25. `POST /api/compras` guarda la compra y suma el stock en una sola transacción. `precio` es el costo unitario.

```json
{
  "idProveedor": 5,
  "lineas": [
    { "idProducto": 48, "cantidad": 10, "precio": 3200.00 }
  ]
}
```

**201 Created** (con cabecera `Location`)

```json
{
  "idCompra": 3,
  "fecha": "2026-12-06",
  "idProveedor": 5,
  "nombreProveedor": "Distribuidora Andina",
  "detalles": [
    {
      "idProducto": 48,
      "codigo": "7701234567890",
      "nombre": "Arroz Diana 1kg",
      "cantidad": 10,
      "precio": 3200.00,
      "subtotal": 32000.00
    }
  ],
  "total": 32000.00
}
```

**400 Bad Request** – el error indica la línea

```json
{
  "detail": "Uno o más campos tienen valores inválidos",
  "instance": "/api/compras",
  "status": 400,
  "title": "Datos inválidos",
  "errores": {
    "lineas[0].precio": "El precio no puede ser negativo"
  }
}
```

Un producto repetido en dos líneas también responde 400. `GET /api/compras` acepta `desde`, `hasta` (aaaa-mm-dd, incluidas) e `idProveedor`.

---

## 7. Ventas

RF-07, RF-09, RF-11 y regla de negocio 2. El usuario se toma del token, el precio es el actual del producto y el stock se descuenta en la misma transacción.

`POST /api/ventas`

```json
{
  "lineas": [
    { "idProducto": 48, "cantidad": 4 }
  ]
}
```

**201 Created** (con cabecera `Location`)

```json
{
  "idVenta": 3,
  "fecha": "2026-12-06",
  "estado": "REGISTRADA",
  "idUsuario": 4,
  "nombreUsuario": "Ana Pérez",
  "detalles": [
    {
      "idProducto": 48,
      "codigo": "7701234567890",
      "nombre": "Arroz Diana 1kg",
      "cantidad": 4,
      "precio": 4500.00,
      "subtotal": 18000.00
    }
  ],
  "total": 18000.00,
  "fechaAnulacion": null,
  "motivoAnulacion": null,
  "idUsuarioAnulacion": null
}
```

**409 Conflict** – no se guarda ninguna línea de la venta

```json
{
  "detail": "Stock insuficiente para el producto Arroz Diana 1kg",
  "instance": "/api/ventas",
  "status": 409,
  "title": "Conflicto con el estado actual"
}
```

`GET /api/ventas` acepta `desde`, `hasta` (aaaa-mm-dd, incluidas) y `estado` (`REGISTRADA` o `ANULADA`).

### Anulación

`POST /api/ventas/{idVenta}/anulacion` (RF-10). Devuelve el stock en la misma transacción.

```json
{
  "motivo": "Error en la cantidad digitada"
}
```

**200 OK** – la misma venta, con estos campos modificados (la fecha está en UTC)

```json
{
  "estado": "ANULADA",
  "fechaAnulacion": "2026-12-06T20:41:14.649554Z",
  "motivoAnulacion": "Error en la cantidad digitada",
  "idUsuarioAnulacion": 1
}
```

**409 Conflict** – `"La venta con id 3 ya está anulada"`

---

## 8. Reportes

`GET /api/reportes/ventas-diarias?fecha=2026-12-06` (RF-12, RF-18). Sin `fecha`, usa hoy. Las anuladas no suman al total.

```json
{
  "fecha": "2026-12-06",
  "ventasRegistradas": 1,
  "ventasAnuladas": 2,
  "totalVendido": 18000.00
}
```

`GET /api/reportes/stock-bajo?umbral=5` (RF-03, RF-22). Incluye los agotados. El valor por defecto, 5, es provisional mientras no exista la configuración de stock mínimo (RF-19).

`GET /api/reportes/proximos-a-vencer?dias=30` (RF-21). Desde hoy hasta dentro de los días indicados (30 por defecto, máximo 3650). No incluye los ya vencidos.

Los dos responden una lista de productos:

```json
[
  {
    "idProducto": 48,
    "codigo": "7701234567890",
    "nombre": "Arroz Diana 1kg",
    "categoria": "Abarrotes",
    "stock": 6,
    "fechaVencimiento": "2026-12-16"
  }
]
```

---

## 9. Usuarios

RF-17 y RNF-02. Solo el administrador. Las respuestas no incluyen la contraseña.

`PATCH /api/usuarios/{idUsuario}/rol`

```json
{
  "rol": "GERENTE"
}
```

**200 OK**

```json
{
  "idUsuario": 8,
  "nombre": "Ana Pérez",
  "correo": "ana.perez@ejemplo.com",
  "rol": "GERENTE"
}
```

- **400:** `"El rol debe ser ADMINISTRADOR, GERENTE, AUXILIAR_INVENTARIOS, CAJERO o COMPRAS"`.
- **403:** también si el solicitante ya no es administrador, aunque su token aún lo diga.
- **409:** `"Un administrador no puede quitarse a sí mismo el rol de administrador"`.

El primer administrador se promueve con `database/promover_administrador.sql`.

---

## Colecciones de Postman

- API del proyecto (AA5-EV03): [`docs/postman/Super-Inter-API.postman_collection.json`](docs/postman/Super-Inter-API.postman_collection.json)
- Autenticación (AA5-EV01 y AA5-EV02): [`docs/postman/Super-Inter-Autenticacion.postman_collection.json`](docs/postman/Super-Inter-Autenticacion.postman_collection.json)
- Entorno: [`docs/postman/Super-Inter-Local.postman_environment.json`](docs/postman/Super-Inter-Local.postman_environment.json). Las credenciales por rol están vacías: se llenan solo en la copia local y no se versionan.
