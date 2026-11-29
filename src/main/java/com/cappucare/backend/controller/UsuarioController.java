package com.cappucare.backend.controller;

import com.cappucare.backend.dto.CrearUsuarioRequest;
import com.cappucare.backend.dto.UsuarioResponse;
import com.cappucare.backend.model.Usuario;
import com.cappucare.backend.repository.UsuarioRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioController(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @GetMapping
    public ResponseEntity<List<UsuarioResponse>> listarUsuarios() {
        List<UsuarioResponse> lista = usuarioRepository.findAll().stream()
                .map(u -> new UsuarioResponse(u.getId(), u.getUsername(), u.getNombreCompleto(), u.getRol(), u.getActivo()))
                .toList();
        return ResponseEntity.ok(lista);
    }

    @PostMapping
    public ResponseEntity<?> crearUsuario(@Valid @RequestBody CrearUsuarioRequest req) {
        String cleanUser = req.username().trim().toLowerCase();
        if (usuarioRepository.existsByUsernameIgnoreCase(cleanUser)) {
            return ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(java.util.Map.of("message", "El nombre de usuario ya existe"));
        }

        Usuario nuevo = new Usuario(
                cleanUser,
                passwordEncoder.encode(req.password()),
                req.nombreCompleto().trim(),
                req.rol()
        );
        Usuario guardado = usuarioRepository.save(nuevo);

        return ResponseEntity.status(HttpStatus.CREATED).body(new UsuarioResponse(
                guardado.getId(),
                guardado.getUsername(),
                guardado.getNombreCompleto(),
                guardado.getRol(),
                guardado.getActivo()
        ));
    }
}
