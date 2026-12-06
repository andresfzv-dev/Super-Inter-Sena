const CLAVE = 'super-inter.sesion';

// El token se guarda en sessionStorage y no en localStorage: se conserva al recargar la página,
// pero se borra al cerrar la pestaña, así que no queda disponible en un equipo compartido, como
// una caja. Riesgo: cualquier JavaScript que se ejecute en la página puede leerlo, así que una
// vulnerabilidad XSS permitiría robarlo. Lo reducen que React escapa los textos que muestra, que
// no se cargan scripts de terceros y que el token vence (60 minutos por defecto). Una cookie
// HttpOnly evitaría esa lectura, pero el backend no usa cookies y exigiría protección CSRF.
function leerGuardada() {
  try {
    return JSON.parse(sessionStorage.getItem(CLAVE));
  } catch {
    return null;
  }
}

// La sesión vive fuera de React porque también la usa clienteHttp, que no es un componente.
// El objeto solo se reemplaza cuando algo cambia, como exige useSyncExternalStore.
let estado = { sesion: leerGuardada(), expirada: false };
const suscriptores = new Set();

function cambiarEstado(nuevo) {
  estado = nuevo;
  suscriptores.forEach((notificar) => notificar());
}

export const obtenerEstado = () => estado;

export function suscribir(notificar) {
  suscriptores.add(notificar);
  return () => suscriptores.delete(notificar);
}

/** @param {{ token: string, usuario: { nombre: string, rol: string } }} respuesta de POST /api/auth/login */
export function iniciarSesion({ token, usuario }) {
  const sesion = { token, usuario };
  sessionStorage.setItem(CLAVE, JSON.stringify(sesion));
  cambiarEstado({ sesion, expirada: false });
}

/** @param {{ expirada?: boolean }} [opciones] expirada indica que la cerró un 401 y no el usuario */
export function cerrarSesion({ expirada = false } = {}) {
  sessionStorage.removeItem(CLAVE);
  cambiarEstado({ sesion: null, expirada });
}
