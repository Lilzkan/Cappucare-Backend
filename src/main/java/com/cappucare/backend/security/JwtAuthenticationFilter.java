package com.cappucare.backend.security;

import com.cappucare.backend.repository.UsuarioRepository;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final UsuarioRepository usuarioRepository;

    public JwtAuthenticationFilter(JwtService jwtService, UsuarioRepository usuarioRepository) {
        this.jwtService = jwtService;
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Claims claims = jwtService.extraerClaims(token);
                String username = claims.getSubject();

                if (username != null) {
                    // El token puede seguir siendo válido aunque el usuario haya
                    // sido desactivado o eliminado: se valida contra la BD.
                    var usuario = usuarioRepository.findByUsernameIgnoreCase(username).orElse(null);
                    if (usuario == null || !Boolean.TRUE.equals(usuario.getActivo())) {
                        SecurityContextHolder.clearContext();
                    } else {
                        var authority = new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name());
                        var auth = new UsernamePasswordAuthenticationToken(
                                usuario.getUsername(), null, List.of(authority));
                        // Nombre real y actualizado, usado por MovimientoService.
                        String nombre = usuario.getNombreCompleto();
                        auth.setDetails(nombre != null && !nombre.isBlank()
                                ? nombre : usuario.getUsername());
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                }
            } catch (JwtException | IllegalArgumentException e) {
                // Token expirado o alterado: se limpia contexto; EntryPoint devolverá 401
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}
