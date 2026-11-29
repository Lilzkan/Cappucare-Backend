package com.cappucare.backend.dto;

import com.cappucare.backend.model.Rol;

public record UsuarioResponse(
        Long id,
        String username,
        String nombreCompleto,
        Rol rol,
        Boolean activo
) {}
