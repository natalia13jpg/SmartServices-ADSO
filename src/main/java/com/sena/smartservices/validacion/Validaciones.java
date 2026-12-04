package com.sena.smartservices.validacion;

import java.util.regex.Pattern;

// Reglas de validación de datos de usuario (RNF06).
// Son métodos estáticos y no dependen de la base de datos ni de Spring,
// por eso se pueden probar fácilmente con pruebas unitarias.
public class Validaciones {

    // Formato básico de correo: texto@dominio.extension
    private static final Pattern CORREO =
            Pattern.compile("^[A-Za-z0-9._%+-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    // Teléfono: solo números, de 7 a 10 dígitos (igual que en el front-end).
    private static final Pattern TELEFONO = Pattern.compile("^\\d{7,10}$");

    // Texto obligatorio: no nulo, no vacío y que no pase del largo de la columna.
    public static boolean textoValido(String texto, int maximo) {
        return texto != null && !texto.trim().isEmpty() && texto.length() <= maximo;
    }

    // Correo con formato válido y máximo 120 caracteres (largo de la columna).
    public static boolean correoValido(String correo) {
        return correo != null && correo.length() <= 120 && CORREO.matcher(correo).matches();
    }

    // Contraseña de 8 a 72 caracteres (RNF05 pide mínimo 8; 72 es el límite de bcrypt).
    public static boolean contrasenaValida(String contrasena) {
        return contrasena != null && contrasena.length() >= 8 && contrasena.length() <= 72;
    }

    // Teléfono de 7 a 10 dígitos.
    public static boolean telefonoValido(String telefono) {
        return telefono != null && TELEFONO.matcher(telefono).matches();
    }

    // Revisa todos los datos del registro. Devuelve el mensaje del primer error
    // encontrado, o null si todo está correcto.
    public static String validarRegistro(String nombre, String apellido, String correo,
                                         String contrasena, String telefono) {
        if (!textoValido(nombre, 100)) {
            return "Error: el nombre es obligatorio (máximo 100 caracteres)";
        }
        if (!textoValido(apellido, 100)) {
            return "Error: el apellido es obligatorio (máximo 100 caracteres)";
        }
        if (!correoValido(correo)) {
            return "Error: el correo no tiene un formato válido";
        }
        if (!contrasenaValida(contrasena)) {
            return "Error: la contraseña debe tener entre 8 y 72 caracteres";
        }
        // El teléfono es opcional: solo se revisa si viene con datos.
        if (!telefono.isEmpty() && !telefonoValido(telefono)) {
            return "Error: el teléfono debe tener entre 7 y 10 dígitos";
        }
        return null;
    }
}
