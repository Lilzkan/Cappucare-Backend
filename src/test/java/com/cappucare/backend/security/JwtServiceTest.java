package com.cappucare.backend.security;

import com.cappucare.backend.model.Rol;
import com.cappucare.backend.model.Usuario;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRETO = "clave-de-prueba-con-al-menos-32-caracteres-123456";

    @Test
    void generaYValidaToken() {
        JwtService service = new JwtService(SECRETO, 60_000);
        Usuario u = new Usuario("admin", "hash", "Admin Prueba", Rol.ADMIN);

        String token = service.generarToken(u);
        var claims = service.extraerClaims(token);

        assertEquals("admin", claims.getSubject());
        assertEquals("ADMIN", claims.get("rol", String.class));
        assertEquals("Admin Prueba", claims.get("nombre", String.class));
    }

    @Test
    void rechazaSecretoCorto() {
        assertThrows(IllegalStateException.class, () -> new JwtService("corto", 60_000));
    }

    @Test
    void secretoVacioGeneraUnoAleatorioSinRomperElArranque() {
        JwtService service = new JwtService("", 60_000);
        String token = service.generarToken(
                new Usuario("u", "hash", "Usuario", Rol.TRABAJADOR));
        assertEquals("u", service.extraerClaims(token).getSubject());
    }

    @Test
    void tokenFirmadoConOtroSecretoNoEsValido() {
        JwtService emisor = new JwtService(SECRETO, 60_000);
        JwtService otro = new JwtService("otra-clave-tambien-larga-con-mas-de-32-caracteres", 60_000);
        String token = emisor.generarToken(
                new Usuario("u", "hash", "Usuario", Rol.TRABAJADOR));
        assertThrows(JwtException.class, () -> otro.extraerClaims(token));
    }
}
