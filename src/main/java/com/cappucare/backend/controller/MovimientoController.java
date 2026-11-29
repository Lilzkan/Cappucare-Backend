package com.cappucare.backend.controller;

import com.cappucare.backend.dto.MovimientoRequest;
import com.cappucare.backend.model.Movimiento;
import com.cappucare.backend.service.MovimientoService;
import jakarta.validation.Valid;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/movimientos")
public class MovimientoController {

    private final MovimientoService movimientoService;

    public MovimientoController(MovimientoService movimientoService) {
        this.movimientoService = movimientoService;
    }

    @GetMapping
    public ResponseEntity<List<Movimiento>> listarTodos() {
        return ResponseEntity.ok(movimientoService.listarTodos());
    }

    @PostMapping
    public ResponseEntity<Movimiento> registrarMovimiento(@Valid @RequestBody MovimientoRequest request) {
        try {
            MovimientoService.Resultado r = movimientoService.registrar(request);
            // 201 = movimiento nuevo; 200 = ya existía (mismo clienteUuid), stock intacto.
            return ResponseEntity
                    .status(r.duplicado() ? HttpStatus.OK : HttpStatus.CREATED)
                    .body(r.movimiento());
        } catch (DataIntegrityViolationException e) {
            // Carrera: dos envíos simultáneos del mismo clienteUuid; el segundo choca con el UNIQUE.
            return movimientoService.buscarPorClienteUuid(request.clienteUuid())
                    .map(ResponseEntity::ok)
                    .orElseThrow(() -> e);
        }
    }
}
