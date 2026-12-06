import { nombreRol } from '../../features/sesion/roles';
import { cerrarSesion } from '../../features/sesion/sesion';
import { useSesion } from '../../features/sesion/useSesion';

export default function Encabezado({ titulo, onAbrirMenu }) {
  const { sesion } = useSesion();

  return (
    <>
      <button
        type="button"
        className="btn btn-icon btn-secondary app-header__menu-toggle"
        aria-label="Abrir menú"
        onClick={onAbrirMenu}
      >
        <svg
          width="20"
          height="20"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="2"
          strokeLinecap="round"
          aria-hidden="true"
        >
          <path d="M4 6h16M4 12h16M4 18h16" />
        </svg>
      </button>
      <div className="app-header__title-group">
        <h1>{titulo}</h1>
      </div>
      <div className="app-header__user">
        {sesion && (
          <div className="app-header__user-info">
            <div className="app-header__user-name">{sesion.usuario.nombre}</div>
            <div className="app-header__user-role">{nombreRol(sesion.usuario.rol)}</div>
          </div>
        )}
        <button type="button" className="btn btn-secondary btn-sm" onClick={() => cerrarSesion()}>
          Cerrar sesión
        </button>
      </div>
    </>
  );
}
