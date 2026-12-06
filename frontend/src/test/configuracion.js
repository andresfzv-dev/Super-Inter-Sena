import '@testing-library/jest-dom/vitest';
import { cleanup } from '@testing-library/react';
import { afterEach } from 'vitest';
import { cerrarSesion } from '../features/sesion/sesion';

// Sin los globales de Vitest, Testing Library no registra su limpieza automática;
// sin esta llamada, el DOM de una prueba se filtraría a la siguiente.
afterEach(() => {
  cleanup();
  // La sesión vive en un módulo; sin borrarla pasaría a la siguiente prueba del archivo.
  cerrarSesion();
});
