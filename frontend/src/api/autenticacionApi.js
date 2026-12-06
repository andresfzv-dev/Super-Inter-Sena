import { solicitar } from './clienteHttp';

export const autenticacionApi = {
  iniciarSesion: (credenciales) =>
    solicitar('/api/auth/login', { metodo: 'POST', cuerpo: credenciales }),
};
