package com.cappucare.backend.service;

import com.cappucare.backend.dto.MovimientoRequest;
import com.cappucare.backend.exception.RecursoNoEncontradoException;
import com.cappucare.backend.exception.StockInsuficienteException;
import com.cappucare.backend.model.Movimiento;
import com.cappucare.backend.model.Producto;
import com.cappucare.backend.model.TipoMovimiento;
import com.cappucare.backend.repository.MovimientoRepository;
import com.cappucare.backend.repository.ProductoRepository;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class MovimientoService {

    /** duplicado = true si ya existía un movimiento con el mismo clienteUuid (no se tocó el stock). */
    public record Resultado(Movimiento movimiento, boolean duplicado) {}

    private final MovimientoRepository movimientoRepository;
    private final ProductoRepository productoRepository;

    public MovimientoService(MovimientoRepository movimientoRepository,
                             ProductoRepository productoRepository) {
        this.movimientoRepository = movimientoRepository;
        this.productoRepository = productoRepository;
    }

    @Transactional(readOnly = true)
    public List<Movimiento> listarTodos() {
        return movimientoRepository.findAll(Sort.by(Sort.Direction.DESC, "fechaHora"));
    }

    /**
     * Un ADMIN ve el historial global; un TRABAJADOR solo sus propios movimientos.
     * Evita que un usuario con rol limitado lea la actividad de los demás.
     */
    @Transactional(readOnly = true)
    public List<Movimiento> listarVisibles(boolean esAdmin, String usuarioResponsable) {
        if (esAdmin) {
            return listarTodos();
        }
        if (usuarioResponsable == null || usuarioResponsable.isBlank()) {
            return List.of();
        }
        return movimientoRepository.findByUsuarioResponsableOrderByFechaHoraDesc(usuarioResponsable.trim());
    }

    @Transactional(readOnly = true)
    public Optional<Movimiento> buscarPorClienteUuid(String clienteUuid) {
        String uuid = normalizar(clienteUuid);
        return uuid == null ? Optional.empty() : movimientoRepository.findByClienteUuid(uuid);
    }

    @Transactional
    public Resultado registrar(MovimientoRequest req) {
        String uuid = normalizar(req.clienteUuid());

        if (uuid != null) {
            Optional<Movimiento> existente = movimientoRepository.findByClienteUuid(uuid);
            if (existente.isPresent()) {
                return new Resultado(existente.get(), true);
            }
        }

        Producto producto = productoRepository.findById(req.productoId())
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con ID: " + req.productoId()));

        // El responsable sale del JWT; un ADMIN puede indicar explícitamente el
        // nombre del operario (lo usa el simulador del panel). Un TRABAJADOR
        // nunca puede suplantar a otro usuario.
        var auth = SecurityContextHolder.getContext().getAuthentication();
        boolean esAdmin = auth != null && auth.getAuthorities().stream()
                .anyMatch(a -> "ROLE_ADMIN".equals(a.getAuthority()));
        String responsable = (auth != null && auth.getDetails() != null)
                ? auth.getDetails().toString()
                : (auth != null ? auth.getName() : "Sistema");
        String solicitado = req.usuarioResponsable();
        if (esAdmin && solicitado != null && !solicitado.isBlank()) {
            String candidato = solicitado.trim();
            if (candidato.matches("^[\\p{L}0-9 ._'-]{1,120}$")) {
                responsable = candidato;
            }
        }

        Movimiento m = new Movimiento();
        m.setClienteUuid(uuid);
        m.setProductoId(producto.getId());
        m.setProductoNombre(producto.getNombre());
        m.setTipo(req.tipo());
        m.setCantidad(req.cantidad());
        m.setMotivo(req.motivo() == null ? "" : req.motivo().trim());
        m.setFechaHora(req.fechaHora() != null ? req.fechaHora() : System.currentTimeMillis());
        m.setUsuarioResponsable(responsable);
        m.setSincronizado(true);

        // Primero el movimiento (si choca el UNIQUE del uuid, falla aquí sin tocar el stock).
        Movimiento guardado = movimientoRepository.save(m);

        int delta = req.tipo() == TipoMovimiento.INGRESO ? req.cantidad() : -req.cantidad();
        if (productoRepository.ajustarStock(producto.getId(), delta) == 0) {
            // La excepción revierte toda la transacción, incluido el movimiento recién insertado.
            if (req.tipo() == TipoMovimiento.SALIDA) {
                throw new StockInsuficienteException("Stock insuficiente para realizar la salida");
            }
            throw new RecursoNoEncontradoException("Producto no encontrado con ID: " + producto.getId());
        }
        return new Resultado(guardado, false);
    }

    private static String normalizar(String uuid) {
        return (uuid == null || uuid.isBlank()) ? null : uuid.trim().toLowerCase();
    }
}
