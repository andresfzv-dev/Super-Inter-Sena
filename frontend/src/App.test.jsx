import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { afterEach, beforeEach, describe, expect, it, vi } from 'vitest';
import App from './App';
import { iniciarSesion } from './features/sesion/sesion';
import { CATEGORIAS, PRODUCTOS, respuestaLogin } from './test/datosPrueba';

// Prueba la aplicación completa, con sus rutas, y solo simula la red.
const TOKEN_VENCIDO = { estado: 401, cuerpo: { detail: 'El token está vencido' } };
let respuestas;

function responder(ruta) {
  const { estado = 200, cuerpo } = respuestas[ruta];
  return Promise.resolve(new Response(JSON.stringify(cuerpo), { status: estado }));
}

async function ingresar(usuario) {
  await usuario.type(screen.getByLabelText(/Correo/), 'ana@ejemplo.com');
  await usuario.type(screen.getByLabelText(/Contraseña/), 'Clave-Segura-2026');
  await usuario.click(screen.getByRole('button', { name: 'Ingresar' }));
}

beforeEach(() => {
  respuestas = {
    '/api/auth/login': { cuerpo: respuestaLogin('CAJERO') },
    '/api/productos': { cuerpo: PRODUCTOS },
    '/api/categorias': { cuerpo: CATEGORIAS },
  };
  vi.stubGlobal('fetch', vi.fn(responder));
  window.history.replaceState(null, '', '/productos');
});

afterEach(() => {
  vi.unstubAllGlobals();
});

describe('inicio de sesión', () => {
  it('lleva a /login si no hay sesión, sin consultar la API', () => {
    render(<App />);

    expect(screen.getByRole('heading', { name: 'Iniciar sesión' })).toBeInTheDocument();
    expect(window.location.pathname).toBe('/login');
    expect(fetch).not.toHaveBeenCalled();
  });

  it('inicia sesión, guarda el token y muestra el listado con el usuario', async () => {
    const usuario = userEvent.setup();
    render(<App />);

    await ingresar(usuario);

    expect(await screen.findByText('Arroz Diana x 500g')).toBeInTheDocument();
    expect(window.location.pathname).toBe('/productos');
    expect(screen.getByText('Ana Pérez')).toBeInTheDocument();
    expect(screen.getByText('Cajero')).toBeInTheDocument();
    expect(sessionStorage.getItem('super-inter.sesion')).toContain('token-CAJERO');
    expect(fetch).toHaveBeenCalledWith(
      '/api/auth/login',
      expect.objectContaining({
        body: '{"correo":"ana@ejemplo.com","contrasena":"Clave-Segura-2026"}',
      }),
    );
  });

  it('muestra el mensaje del backend si las credenciales son incorrectas', async () => {
    respuestas['/api/auth/login'] = {
      estado: 401,
      cuerpo: { detail: 'Correo o contraseña incorrectos' },
    };
    const usuario = userEvent.setup();
    render(<App />);

    await ingresar(usuario);

    expect(await screen.findByRole('alert')).toHaveTextContent('Correo o contraseña incorrectos');
    expect(screen.getByRole('button', { name: 'Ingresar' })).toBeEnabled();
    expect(sessionStorage).toHaveLength(0);
  });

  it('muestra los errores 400 junto a cada campo', async () => {
    respuestas['/api/auth/login'] = {
      estado: 400,
      cuerpo: { detail: 'Datos inválidos', errores: { correo: 'El correo es obligatorio' } },
    };
    const usuario = userEvent.setup();
    render(<App />);

    await usuario.click(screen.getByRole('button', { name: 'Ingresar' }));

    expect(await screen.findByText('El correo es obligatorio')).toBeInTheDocument();
    expect(screen.getByLabelText(/Correo/)).toHaveAttribute('aria-invalid', 'true');
  });

  it('vuelve a /login con un aviso cuando la API responde 401', async () => {
    respuestas['/api/productos'] = TOKEN_VENCIDO;
    iniciarSesion(respuestaLogin('CAJERO'));
    render(<App />);

    expect(await screen.findByRole('alert')).toHaveTextContent('Tu sesión terminó');
    expect(window.location.pathname).toBe('/login');
    expect(sessionStorage).toHaveLength(0);
  });

  it('cierra la sesión desde el encabezado', async () => {
    const usuario = userEvent.setup();
    iniciarSesion(respuestaLogin('CAJERO'));
    render(<App />);
    await screen.findByText('Arroz Diana x 500g');

    await usuario.click(screen.getByRole('button', { name: 'Cerrar sesión' }));

    expect(screen.getByRole('heading', { name: 'Iniciar sesión' })).toBeInTheDocument();
    expect(screen.queryByRole('alert')).not.toBeInTheDocument();
    expect(sessionStorage).toHaveLength(0);
  });
});
