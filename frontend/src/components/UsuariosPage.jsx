import { useEffect, useState } from 'react';
import './UsuariosPage.css';
import UserTable from './UserTable';
import ConfirmDialog from './ConfirmDialog';
import InputField from './InputField';
import SelectField from './SelectField';
import { listarUsuarios, actualizarUsuario, eliminarUsuario } from '../api/usuariosApi';

// Pantalla de gestión de usuarios: listar, editar y eliminar.
// Los datos vienen de la API (solo para administradores).
// Props:
//   idAdmin -> id del administrador que inició sesión (la API verifica su rol)
//   roles   -> lista de roles que se pueden elegir
function UsuariosPage({ idAdmin, roles }) {
  // Estado: lista de usuarios que devuelve la API.
  const [usuarios, setUsuarios] = useState([]);

  // Estado: mensaje de error al cargar la lista (vacío si todo va bien).
  const [error, setError] = useState('');

  // Estado: contador que, al aumentar, hace que la lista se vuelva a pedir a la API.
  const [version, setVersion] = useState(0);

  // Estado: usuario que se va a eliminar (null si no hay ninguno).
  const [usuarioAEliminar, setUsuarioAEliminar] = useState(null);

  // Estado: usuario que se está editando (null si no hay ninguno).
  const [usuarioAEditar, setUsuarioAEditar] = useState(null);

  // Estado: valores del formulario de edición.
  const [telefono, setTelefono] = useState('');
  const [rol, setRol] = useState('');
  const [errorTelefono, setErrorTelefono] = useState('');

  // Pide la lista a la API al abrir la pantalla y cada vez que cambia "version".
  useEffect(() => {
    let vigente = true;

    async function cargar() {
      try {
        const resultado = await listarUsuarios(idAdmin);
        if (!vigente) return;
        if (resultado.ok) {
          setUsuarios(resultado.usuarios);
          setError('');
        } else {
          setError(resultado.mensaje);
        }
      } catch {
        if (vigente) setError('No se pudo conectar con el servidor. Verifique que la API esté encendida.');
      }
    }

    cargar();
    return () => {
      vigente = false;
    };
  }, [idAdmin, version]);

  // Abre la ventana de edición con los datos actuales del usuario.
  function abrirEdicion(usuario) {
    setUsuarioAEditar(usuario);
    setTelefono(usuario.telefono ?? '');
    setRol(usuario.rol);
    setErrorTelefono('');
  }

  // Guarda los cambios en la API (solo teléfono y rol, igual que UsuarioDAO.actualizar).
  async function guardarEdicion() {
    if (!/^\d{7,10}$/.test(telefono)) {
      setErrorTelefono('Solo números (7 a 10 dígitos)');
      return;
    }

    try {
      const resultado = await actualizarUsuario(idAdmin, usuarioAEditar.idUsuario, telefono, rol);
      alert(resultado.mensaje);
      if (resultado.ok) {
        setUsuarioAEditar(null);
        setVersion(version + 1); // vuelve a pedir la lista
      }
    } catch {
      alert('No se pudo conectar con el servidor.');
    }
  }

  // Elimina en la API al usuario confirmado.
  async function confirmarEliminacion() {
    try {
      const resultado = await eliminarUsuario(idAdmin, usuarioAEliminar.idUsuario);
      alert(resultado.mensaje);
      setUsuarioAEliminar(null);
      if (resultado.ok) {
        setVersion(version + 1); // vuelve a pedir la lista
      }
    } catch {
      alert('No se pudo conectar con el servidor.');
    }
  }

  return (
    <section className="usuarios">
      <h2 className="usuarios__titulo">Usuarios</h2>
      <p className="usuarios__subtitulo">Lista de usuarios registrados en el sistema</p>

      {error && <p className="tabla__vacia">{error}</p>}

      <UserTable
        usuarios={usuarios}
        onEditar={abrirEdicion}
        onEliminar={setUsuarioAEliminar}
      />

      {/* Ventana de confirmación para eliminar */}
      {usuarioAEliminar && (
        <ConfirmDialog
          titulo="Eliminar usuario"
          mensaje={`¿Seguro que desea eliminar a ${usuarioAEliminar.nombre} ${usuarioAEliminar.apellido}? Esta acción no se puede deshacer.`}
          textoConfirmar="Eliminar"
          variante="peligro"
          onConfirmar={confirmarEliminacion}
          onCancelar={() => setUsuarioAEliminar(null)}
        />
      )}

      {/* Ventana para editar teléfono y rol */}
      {usuarioAEditar && (
        <ConfirmDialog
          titulo="Editar usuario"
          mensaje={`${usuarioAEditar.nombre} ${usuarioAEditar.apellido}`}
          textoConfirmar="Guardar"
          onConfirmar={guardarEdicion}
          onCancelar={() => setUsuarioAEditar(null)}
        >
          <InputField
            etiqueta="Teléfono"
            nombre="telefonoEditar"
            tipo="tel"
            valor={telefono}
            onChange={(e) => setTelefono(e.target.value)}
            error={errorTelefono}
          />
          <SelectField
            etiqueta="Rol"
            nombre="rolEditar"
            opciones={roles}
            valor={rol}
            onChange={(e) => setRol(e.target.value)}
          />
        </ConfirmDialog>
      )}
    </section>
  );
}

export default UsuariosPage;