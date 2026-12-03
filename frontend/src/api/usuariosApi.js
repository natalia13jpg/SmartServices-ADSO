// Llamadas a la API (backend Spring Boot).
// Todas las funciones devuelven un objeto simple para que los componentes
// no tengan que preocuparse por los detalles de fetch.

const API_URL = 'http://localhost:8080/api/usuarios';

// Registro: POST /api/usuarios/registro
// La API espera los datos como formulario (no como JSON).
export async function registrarUsuario({ nombre, apellido, correo, contrasena, telefono, rol }) {
  const cuerpo = new URLSearchParams({
    nombre,
    apellido,
    usuario: correo, // en la API el "usuario" es el correo
    contrasena,
    telefono,
    rol,
  });

  const respuesta = await fetch(`${API_URL}/registro`, { method: 'POST', body: cuerpo });
  const mensaje = await respuesta.text();
  return { ok: respuesta.ok, mensaje };
}

// Login: POST /api/usuarios/login
// Si es correcto, la API devuelve los datos del usuario (con su rol).
export async function iniciarSesion(correo, contrasena) {
  const cuerpo = new URLSearchParams({ usuario: correo, contrasena });

  const respuesta = await fetch(`${API_URL}/login`, { method: 'POST', body: cuerpo });

  if (respuesta.ok) {
    return { ok: true, usuario: await respuesta.json() };
  }
  return { ok: false, mensaje: await respuesta.text() };
}