package com.cappucare.backend.dto;

import com.cappucare.backend.model.TipoMovimiento;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record MovimientoRequest(
        @NotBlank @Size(max = 30) String productoId,
        @NotNull TipoMovimiento tipo,
        @NotNull @Positive @Max(1_000_000) Integer cantidad,
        @NotBlank @Size(min = 3, max = 500) String motivo,
        Long fechaHora,
        // TEMPORAL: cuando exista JWT, el responsable saldrá del token y este campo se elimina.
        @NotBlank @Size(max = 120) String usuarioResponsable,
        // Opcional (apps antiguas no lo envían). Formato UUID canónico.
        @Pattern(regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
        String clienteUuid
) {}
