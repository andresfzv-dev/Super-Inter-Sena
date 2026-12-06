const NOMBRES = {
  ADMINISTRADOR: 'Administrador',
  GERENTE: 'Gerente',
  AUXILIAR_INVENTARIOS: 'Auxiliar de inventarios',
  CAJERO: 'Cajero',
  COMPRAS: 'Compras',
};

export const nombreRol = (rol) => NOMBRES[rol] ?? rol;

// Misma regla de SeguridadConfig en el backend. Aquí solo evita mostrar acciones que terminarían
// en un 403; quien protege los datos es el backend.
export const puedeModificarProductos = (rol) =>
  rol === 'ADMINISTRADOR' || rol === 'AUXILIAR_INVENTARIOS';
