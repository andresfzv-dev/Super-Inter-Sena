import { useSyncExternalStore } from 'react';
import { obtenerEstado, suscribir } from './sesion';

/** Sesión actual (null si no hay) y si la anterior terminó por un token vencido o inválido. */
export function useSesion() {
  return useSyncExternalStore(suscribir, obtenerEstado);
}
