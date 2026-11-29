package com.cappucare.backend.dto;

import com.cappucare.backend.model.Categoria;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ProductoUpdateRequest(
        @NotBlank String nombre,
        String descripcion,
        @NotNull Categoria categoria,
        @NotBlank String unidadMedida,
        @NotNull @Min(0) Integer stockMinimo,
        @NotBlank String ubicacion,
        @NotBlank String estado,
        Long version
) {}
