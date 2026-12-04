package com.sena.smartservices.controlador;

import com.sena.smartservices.dao.UsuarioDAO;
import com.sena.smartservices.modelo.Usuario;
import com.sena.smartservices.validacion.Validaciones;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Controlador REST: recibe las solicitudes HTTP que llegan desde fuera de la
// aplicación (por ejemplo, desde Postman o desde React) y devuelve una respuesta.
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    // El DAO es quien realmente consulta la base de datos MySQL.
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    // Roles que se pueden elegir al registrarse. "Negocio" corresponde al
    // comerciante del RF01. "Administrador" no se permite en el registro
    // público: ese rol se asigna directamente en la base de datos.
    private static final List<String> ROLES_PERMITIDOS = List.of("Cliente", "Negocio");

    // Roles válidos al editar un usuario (aquí el administrador sí puede asignar cualquiera).
    private static final List<String> ROLES_VALIDOS = List.of("Administrador", "Cliente", "Negocio");

    // Mensaje para quien intenta usar la gestión de usuarios sin ser administrador.
    private static final String SIN_PERMISO = "Acceso denegado: se requiere rol Administrador";

    // REGISTRO: POST /api/usuarios/registro
    // Valida los datos y, si son correctos, guarda el usuario en la base de datos.
    @PostMapping("/registro")
    public ResponseEntity<String> registrar(
            @RequestParam String nombre,
            @RequestParam String apellido,
            @RequestParam String usuario,      // el usuario es el correo
            @RequestParam String contrasena,
            @RequestParam(defaultValue = "") String telefono,
            @RequestParam(defaultValue = "Cliente") String rol) {

        // Se rechaza cualquier rol que no esté permitido.
        if (!ROLES_PERMITIDOS.contains(rol)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Error: el rol debe ser Cliente o Negocio");
        }

        // Validación de datos en el backend (RNF06).
        String errorValidacion = Validaciones.validarRegistro(
                nombre, apellido, usuario, contrasena, telefono);
        if (errorValidacion != null) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(errorValidacion);
        }

        Usuario nuevo = new Usuario(nombre, apellido, usuario, telefono,
                contrasena, rol, true);

        if (usuarioDAO.registrar(nuevo)) {
            return ResponseEntity.status(HttpStatus.CREATED)
                    .body("Usuario registrado satisfactoriamente");
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body("Error: no se pudo registrar el usuario (el correo ya existe o hay datos inválidos)");
    }

    // INICIO DE SESIÓN: POST /api/usuarios/login
    // Recibe usuario y contraseña. Si coinciden con la base de datos, responde
    // con los datos del usuario (sin la contraseña) para que el front-end sepa
    // quién ingresó y con qué rol.
    @PostMapping("/login")
    public ResponseEntity<?> login(
            @RequestParam String usuario,
            @RequestParam String contrasena) {

        Usuario encontrado = usuarioDAO.autenticar(usuario, contrasena);

        if (encontrado != null) {
            Map<String, Object> datos = new LinkedHashMap<>();
            datos.put("idUsuario", encontrado.getIdUsuario());
            datos.put("nombre", encontrado.getNombre());
            datos.put("apellido", encontrado.getApellido());
            datos.put("correo", encontrado.getCorreo());
            datos.put("telefono", encontrado.getTelefono());
            datos.put("rol", encontrado.getRol());
            return ResponseEntity.ok(datos);
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body("Error en la autenticación: usuario o contraseña incorrectos");
    }

    // LISTAR: GET /api/usuarios
    // Devuelve todos los usuarios (sin la contraseña). Solo para administradores:
    // el encabezado X-Usuario-Id trae el id de quien hace la petición.
    @GetMapping
    public ResponseEntity<?> listar(@RequestHeader("X-Usuario-Id") int idSolicitante) {
        if (!usuarioDAO.esAdministrador(idSolicitante)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(SIN_PERMISO);
        }

        List<Map<String, Object>> lista = new ArrayList<>();
        for (Usuario u : usuarioDAO.listar()) {
            Map<String, Object> fila = new LinkedHashMap<>();
            fila.put("idUsuario", u.getIdUsuario());
            fila.put("nombre", u.getNombre());
            fila.put("apellido", u.getApellido());
            fila.put("correo", u.getCorreo());
            fila.put("telefono", u.getTelefono());
            fila.put("rol", u.getRol());
            fila.put("estado", u.isEstado());
            lista.add(fila);
        }
        return ResponseEntity.ok(lista);
    }

    // EDITAR: PUT /api/usuarios/{id}
    // Cambia el teléfono y el rol de un usuario. Solo para administradores.
    @PutMapping("/{id}")
    public ResponseEntity<String> actualizar(
            @PathVariable int id,
            @RequestHeader("X-Usuario-Id") int idSolicitante,
            @RequestParam String telefono,
            @RequestParam String rol) {

        if (!usuarioDAO.esAdministrador(idSolicitante)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(SIN_PERMISO);
        }
        if (!ROLES_VALIDOS.contains(rol)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Error: el rol debe ser Administrador, Cliente o Negocio");
        }
        if (!Validaciones.telefonoValido(telefono)) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Error: el teléfono debe tener entre 7 y 10 dígitos");
        }

        Usuario cambios = new Usuario();
        cambios.setIdUsuario(id);
        cambios.setTelefono(telefono);
        cambios.setRol(rol);

        if (usuarioDAO.actualizar(cambios)) {
            return ResponseEntity.ok("Usuario actualizado satisfactoriamente");
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Error: no se encontró el usuario o no se pudo actualizar");
    }

    // ELIMINAR: DELETE /api/usuarios/{id}
    // Borra un usuario. Solo para administradores. Un administrador no puede
    // eliminar su propia cuenta, para no quedarse sin acceso.
    @DeleteMapping("/{id}")
    public ResponseEntity<String> eliminar(
            @PathVariable int id,
            @RequestHeader("X-Usuario-Id") int idSolicitante) {

        if (!usuarioDAO.esAdministrador(idSolicitante)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(SIN_PERMISO);
        }
        if (id == idSolicitante) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body("Error: no puede eliminar su propia cuenta");
        }

        if (usuarioDAO.eliminar(id)) {
            return ResponseEntity.ok("Usuario eliminado satisfactoriamente");
        }
        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body("Error: no se encontró el usuario o no se pudo eliminar");
    }
}