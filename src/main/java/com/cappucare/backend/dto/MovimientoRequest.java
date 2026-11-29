package com.cappucare.backend.dto;

import com.cappucare.backend.model.TipoMovimiento;
import jakarta.validation.constraints.*;

public record MovimientoRequest(
        @NotBlank @Size(max = 30) String productoId,
        @NotNull TipoMovimiento tipo,
        @NotNull @Positive @Max(1_000_000) Integer cantidad,
        @NotBlank @Size(min = 3, max = 500) String motivo,
        Long fechaHora,
        @Size(max = 120) String usuarioResponsable,
        @Pattern(regexp = "^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$")
        String clienteUuid
) {}
