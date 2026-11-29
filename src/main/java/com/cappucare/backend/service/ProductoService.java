package com.cappucare.backend.service;

import com.cappucare.backend.dto.ProductoUpdateRequest;
import com.cappucare.backend.exception.RecursoNoEncontradoException;
import com.cappucare.backend.model.Producto;
import com.cappucare.backend.repository.ProductoRepository;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@Transactional
public class ProductoService {

    private final ProductoRepository productoRepository;

    public ProductoService(ProductoRepository productoRepository) {
        this.productoRepository = productoRepository;
    }

    public List<Producto> listarTodos() {
        return productoRepository.findAll();
    }

    public Producto buscarPorId(String id) {
        return productoRepository.findById(id)
                .orElseThrow(() -> new RecursoNoEncontradoException(
                        "Producto no encontrado con ID/SKU: " + id));
    }

    public Producto crear(Producto producto) {
        if (producto == null) {
            throw new IllegalArgumentException("El producto no puede ser nulo");
        }
        validarProducto(producto);

        if (productoRepository.existsById(producto.getId())) {
            throw new DataIntegrityViolationException(
                    "Ya existe un producto con ID: " + producto.getId());
        }
        if (producto.getVersion() == null) {
            producto.setVersion(1L);
        }
        if (producto.getEstado() == null || producto.getEstado().isBlank()) {
            producto.setEstado("Disponible");
        }
        if (producto.getCantidadDisponible() == null) {
            producto.setCantidadDisponible(0);
        }
        return productoRepository.save(producto);
    }

    private void validarProducto(Producto p) {
        if (p.getId() == null || p.getId().isBlank()) {
            throw new IllegalArgumentException("El ID/SKU del producto es obligatorio");
        }
        String id = p.getId().trim();
        if (id.length() > 30) {
            throw new IllegalArgumentException("El ID/SKU no puede superar 30 caracteres");
        }
        if (!id.matches("^[A-Za-z0-9_-]+$")) {
            throw new IllegalArgumentException(
                    "El ID/SKU solo puede contener letras, números, guion y guion bajo");
        }
        if (p.getNombre() == null || p.getNombre().isBlank()) {
            throw new IllegalArgumentException("El nombre del producto es obligatorio");
        }
        if (p.getCategoria() == null) {
            throw new IllegalArgumentException("La categoría del producto es obligatoria");
        }
        if (p.getUnidadMedida() == null || p.getUnidadMedida().isBlank()) {
            throw new IllegalArgumentException("La unidad de medida es obligatoria");
        }
        if (p.getUbicacion() == null || p.getUbicacion().isBlank()) {
            throw new IllegalArgumentException("La ubicación es obligatoria");
        }
        if (p.getCantidadDisponible() != null && p.getCantidadDisponible() < 0) {
            throw new IllegalArgumentException("El stock inicial no puede ser negativo");
        }
        if (p.getStockMinimo() == null || p.getStockMinimo() < 0) {
            throw new IllegalArgumentException("El stock mínimo debe ser mayor o igual a 0");
        }
        p.setId(id);
    }

    public Producto actualizarSinStock(String id, ProductoUpdateRequest req) {
        Producto existente = buscarPorId(id);

        // Optimistic locking del lado del cliente: si el cliente edita sobre una
        // versión vieja, se rechaza para no pisar cambios de stock concurrentes.
        if (req.version() != null && !req.version().equals(existente.getVersion())) {
            throw new ObjectOptimisticLockingFailureException(Producto.class, id);
        }

        existente.setNombre(req.nombre().trim());
        existente.setDescripcion(req.descripcion());
        existente.setCategoria(req.categoria());
        // NO se toca existente.getCantidadDisponible() para proteger la concurrencia de movimientos
        existente.setUnidadMedida(req.unidadMedida().trim());
        existente.setStockMinimo(req.stockMinimo());
        existente.setUbicacion(req.ubicacion().trim());
        existente.setEstado(req.estado().trim());
        return productoRepository.save(existente);
    }

    public void eliminar(String id) {
        if (!productoRepository.existsById(id)) {
            throw new RecursoNoEncontradoException(
                    "Producto no encontrado con ID/SKU: " + id);
        }
        productoRepository.deleteById(id);
    }
}
