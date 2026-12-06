-- =====================================================================
-- Promoción del primer administrador
-- El registro público siempre crea usuarios CAJERO y solo un administrador
-- puede cambiar roles, así que el primero se promueve a mano, una sola vez.
-- Los demás roles se asignan con PATCH /api/usuarios/{id}/rol.
--
-- Requisito: el usuario ya se registró con POST /api/auth/registro.
-- Uso, como postgres (el correo se recibe como variable de psql):
--   psql -U postgres -d super-inter -v correo=CORREO -f database/promover_administrador.sql
--
-- El usuario debe iniciar sesión de nuevo: el token guarda el rol que tenía
-- cuando se emitió.
-- =====================================================================

\set ON_ERROR_STOP on

\if :{?correo}
\else
    \echo 'Falta el correo. Agregue: -v correo=CORREO'
    \quit
\endif

-- :'correo' lo escribe psql como literal con comillas, así que el valor no puede alterar
-- la sentencia. Se normaliza igual que en la aplicación: sin espacios y en minúsculas.
UPDATE usuarios
SET rol = 'ADMINISTRADOR'
WHERE correo = lower(btrim(:'correo'))
RETURNING id_usuario, correo, rol;

-- Un UPDATE que no encuentra filas no es un error para PostgreSQL; sin este aviso
-- parecería que la promoción se hizo.
SELECT :ROW_COUNT = 0 AS sin_cambios \gset
\if :sin_cambios
    \echo 'No existe un usuario con ese correo. Regístrelo primero con POST /api/auth/registro'
\endif
