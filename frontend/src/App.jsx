import { useState } from 'react';
import './App.css';
import Navbar from './components/Navbar';
import LoginForm from './components/LoginForm';
import RegisterForm from './components/RegisterForm';
import UsuariosPage from './components/UsuariosPage';
import { registrarUsuario, iniciarSesion } from './api/usuariosApi';

// Roles que se pueden elegir al registrarse (la API rechaza Administrador).
const rolesRegistro = ['Cliente', 'Negocio'];

// Roles de la tabla usuarios; se usan al editar un usuario.
const roles = ['Administrador', 'Cliente', 'Negocio'];

// Usuarios de ejemplo para la pantalla de gestión.
// Se reemplazarán por los datos reales de la API en el siguiente paso.
const usuariosEjemplo = [
  {
    idUsuario: 1,
    nombre: 'Laura',
    apellido: 'Gómez',
    correo: 'laura.gomez@ejemplo.com',
    telefono: '3001234567',
    rol: 'Administrador',
    estado: true,
  },
  {
    idUsuario: 2,
    nombre: 'Carlos',
    apellido: 'Rojas',
    correo: 'carlos.rojas@ejemplo.com',
    telefono: '3109876543',
    rol: 'Negocio',
    estado: true,
  },
  {
    idUsuario: 3,
    nombre: 'Marta',
    apellido: 'Pérez',
    correo: 'marta.perez@ejemplo.com',
    telefono: '3201112233',
    rol: 'Cliente',
    estado: false,
  },
];

function App() {
  // Estado: guarda qué pantalla se está mostrando.
  const [pagina, setPagina] = useState('login');

  // Estado: usuario que inició sesión (null si no hay sesión).
  const [sesion, setSesion] = useState(null);

  // Estado: lista de usuarios del sistema (por ahora de ejemplo).
  const [usuarios, setUsuarios] = useState(usuariosEjemplo);

  // Control de acceso: "Usuarios" solo aparece para el Administrador.
  const enlaces = [
    { id: 'login', texto: 'Iniciar sesión' },
    { id: 'registro', texto: 'Registrarse' },
    ...(sesion?.rol === 'Administrador' ? [{ id: 'usuarios', texto: 'Usuarios' }] : []),
  ];

  // Envía el registro a la API.
  async function manejarRegistro(datos) {
    // El formulario pide un solo campo "nombre completo": la primera palabra
    // es el nombre y el resto el apellido.
    const partes = datos.nombre.trim().split(/\s+/);

    try {
      const resultado = await registrarUsuario({
        nombre: partes[0],
        apellido: partes.slice(1).join(' '),
        correo: datos.correo,
        contrasena: datos.clave,
        telefono: datos.telefono,
        rol: datos.rol,
      });

      if (resultado.ok) {
        alert('Registro exitoso. Ya puede iniciar sesión.');
        setPagina('login');
      } else {
        alert(resultado.mensaje);
      }
    } catch {
      alert('No se pudo conectar con el servidor. Verifique que la API esté encendida.');
    }
  }

  // Envía el login a la API.
  async function manejarLogin(datos) {
    try {
      const resultado = await iniciarSesion(datos.correo, datos.clave);

      if (resultado.ok) {
        setSesion(resultado.usuario);
        alert(`Bienvenido, ${resultado.usuario.nombre}. Rol: ${resultado.usuario.rol}`);
        if (resultado.usuario.rol === 'Administrador') {
          setPagina('usuarios');
        }
      } else {
        alert(resultado.mensaje);
      }
    } catch {
      alert('No se pudo conectar con el servidor. Verifique que la API esté encendida.');
    }
  }

  return (
    <>
      <Navbar enlaces={enlaces} paginaActual={pagina} onNavegar={setPagina} />

      {pagina === 'login' && (
        <LoginForm
          onIngresar={manejarLogin}
          onCrearCuenta={() => setPagina('registro')}
        />
      )}

      {pagina === 'registro' && (
        <RegisterForm
          roles={rolesRegistro}
          onRegistrar={manejarRegistro}
          onIrALogin={() => setPagina('login')}
        />
      )}

      {pagina === 'usuarios' && sesion?.rol === 'Administrador' && (
        <UsuariosPage usuarios={usuarios} setUsuarios={setUsuarios} roles={roles} />
      )}
    </>
  );
}

export default App;