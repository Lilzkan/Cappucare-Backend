package com.cappucare.backend.service;

import com.cappucare.backend.dto.ProductoUpdateRequest;
import com.cappucare.backend.exception.RecursoNoEncontradoException;
import com.cappucare.backend.model.Producto;
import com.cappucare.backend.repository.ProductoRepository;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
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
        if (productoRepository.existsById(producto.getId())) {
            throw new DataIntegrityViolationException(
                    "Ya existe un producto con ID: " + producto.getId());
        }
        if (producto.getVersion() == null) {
            producto.setVersion(1L);
        }
        if (producto.getEstado() == null) {
            producto.setEstado("Disponible");
        }
        if (producto.getCantidadDisponible() == null) {
            producto.setCantidadDisponible(0);
        }
        return productoRepository.save(producto);
    }

    public Producto actualizarSinStock(String id, ProductoUpdateRequest req) {
        Producto existente = buscarPorId(id);
        existente.setNombre(req.nombre().trim());
        existente.setDescripcion(req.descripcion());
        existente.setCategoria(req.categoria());
        // NO se toca existente.getCantidadDisponible() para proteger la concurrencia de movimientos
        existente.setUnidadMedida(req.unidadMedida().trim());
        existente.setStockMinimo(req.stockMinimo());
        existente.setUbicacion(req.ubicacion().trim());
        existente.setEstado(req.estado().trim());
        if (req.version() != null) {
            existente.setVersion(req.version());
        }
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
