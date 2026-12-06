import { Navigate, Outlet } from 'react-router';
import { useSesion } from './useSesion';

/**
 * Solo muestra las rutas internas con sesión iniciada. Como está suscrita a la sesión, también
 * lleva a /login cuando el usuario la cierra o cuando clienteHttp la borra por un 401.
 */
export default function RutaProtegida() {
  const { sesion } = useSesion();

  return sesion ? <Outlet /> : <Navigate to="/login" replace />;
}
