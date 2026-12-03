package com.sena.smartservices.controlador;

import com.sena.smartservices.dao.UsuarioDAO;
import com.sena.smartservices.modelo.Usuario;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

// Controlador REST: recibe las solicitudes HTTP que llegan desde fuera de la
// aplicación (por ejemplo, desde Postman) y devuelve una respuesta.
@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    // El DAO es quien realmente consulta la base de datos MySQL.
    private final UsuarioDAO usuarioDAO = new UsuarioDAO();

    // Roles que se pueden elegir al registrarse. "Negocio" corresponde al
    // comerciante del RF01. "Administrador" no se permite en el registro
    // público: ese rol se asigna directamente en la base de datos.
    private static final List<String> ROLES_PERMITIDOS = List.of("Cliente", "Negocio");

    // REGISTRO: POST /api/usuarios/registro
    // Recibe los datos del usuario y lo guarda en la base de datos.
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
}