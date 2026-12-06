import { useState } from 'react';
import { Navigate } from 'react-router';
import { autenticacionApi } from '../../api/autenticacionApi';
import Alerta from '../../components/ui/Alerta';
import CampoFormulario from '../../components/ui/CampoFormulario';
import { useTituloPagina } from '../../hooks/useTituloPagina';
import { iniciarSesion } from './sesion';
import { useSesion } from './useSesion';

export default function LoginPage() {
  useTituloPagina('Iniciar sesión');
  const { sesion, expirada } = useSesion();

  const [correo, setCorreo] = useState('');
  const [contrasena, setContrasena] = useState('');
  const [errores, setErrores] = useState({});
  const [errorGeneral, setErrorGeneral] = useState(null);
  const [enviando, setEnviando] = useState(false);

  // Cubre los dos casos: abrir /login con la sesión iniciada y terminar de iniciarla.
  if (sesion) {
    return <Navigate to="/" replace />;
  }

  async function enviar(evento) {
    evento.preventDefault();
    setErrores({});
    setErrorGeneral(null);
    setEnviando(true);
    try {
      iniciarSesion(await autenticacionApi.iniciarSesion({ correo, contrasena }));
    } catch (error) {
      // Los campos vacíos los valida el backend (400 con errores por campo).
      if (error.estado === 400) {
        setErrores(error.errores);
      } else {
        setErrorGeneral(error.message);
      }
      setEnviando(false);
    }
  }

  return (
    <div className="auth-shell">
      <div className="auth-side">
        <span className="sidebar__brand-logo">SI</span>
        <p className="auth-side__title">Super Inter</p>
        <p>Sistema de Gestión Integral</p>
      </div>
      <main className="auth-panel">
        <form className="auth-form" onSubmit={enviar} noValidate>
          <h1>Iniciar sesión</h1>
          <p>Ingresa con tu correo y contraseña.</p>

          {expirada && !errorGeneral && (
            <Alerta tipo="warning">Tu sesión terminó. Inicia sesión nuevamente.</Alerta>
          )}
          {errorGeneral && <Alerta tipo="danger">{errorGeneral}</Alerta>}

          <CampoFormulario
            id="correo"
            etiqueta="Correo"
            type="email"
            autoComplete="username"
            requerido
            value={correo}
            error={errores.correo}
            onChange={(evento) => setCorreo(evento.target.value)}
          />
          <CampoFormulario
            id="contrasena"
            etiqueta="Contraseña"
            type="password"
            autoComplete="current-password"
            requerido
            value={contrasena}
            error={errores.contrasena}
            onChange={(evento) => setContrasena(evento.target.value)}
          />
          <button type="submit" className="btn btn-primary btn-block" disabled={enviando}>
            {enviando ? 'Ingresando...' : 'Ingresar'}
          </button>
        </form>
      </main>
    </div>
  );
}
