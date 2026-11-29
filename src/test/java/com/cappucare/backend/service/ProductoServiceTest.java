package com.cappucare.backend.service;

import com.cappucare.backend.dto.ProductoUpdateRequest;
import com.cappucare.backend.model.Categoria;
import com.cappucare.backend.model.Producto;
import com.cappucare.backend.repository.ProductoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductoServiceTest {

    @Mock
    private ProductoRepository productoRepository;
    @InjectMocks
    private ProductoService service;

    private static Producto producto() {
        return new Producto("CAP-201", "Cinturón", "desc", Categoria.PROTECCION,
                10, "Unidad", 2, "Vitrina", "Disponible", 7L);
    }

    private static ProductoUpdateRequest update(Long version) {
        return new ProductoUpdateRequest("Nuevo nombre", "desc", Categoria.PROTECCION,
                "Unidad", 2, "Vitrina", "Disponible", version);
    }

    @Test
    void crearRechazaIdVacio() {
        Producto p = producto();
        p.setId("  ");
        assertThrows(IllegalArgumentException.class, () -> service.crear(p));
        verify(productoRepository, never()).save(any());
    }

    @Test
    void crearRechazaStockNegativo() {
        Producto p = producto();
        p.setCantidadDisponible(-1);
        assertThrows(IllegalArgumentException.class, () -> service.crear(p));
        verify(productoRepository, never()).save(any());
    }

    @Test
    void actualizarRechazaVersionObsoleta() {
        when(productoRepository.findById("CAP-201")).thenReturn(Optional.of(producto()));
        assertThrows(ObjectOptimisticLockingFailureException.class,
                () -> service.actualizarSinStock("CAP-201", update(6L)));
        verify(productoRepository, never()).save(any());
    }

    @Test
    void actualizarNoTocaElStock() {
        Producto p = producto();
        when(productoRepository.findById("CAP-201")).thenReturn(Optional.of(p));
        when(productoRepository.save(any())).thenAnswer(i -> i.getArgument(0));

        Producto actualizado = service.actualizarSinStock("CAP-201", update(7L));

        assertEquals(10, actualizado.getCantidadDisponible());
        assertEquals("Nuevo nombre", actualizado.getNombre());
    }
}
