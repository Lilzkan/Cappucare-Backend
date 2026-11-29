package com.cappucare.backend.service;

import com.cappucare.backend.dto.MovimientoRequest;
import com.cappucare.backend.exception.StockInsuficienteException;
import com.cappucare.backend.model.Categoria;
import com.cappucare.backend.model.Movimiento;
import com.cappucare.backend.model.Producto;
import com.cappucare.backend.model.Rol;
import com.cappucare.backend.model.TipoMovimiento;
import com.cappucare.backend.repository.MovimientoRepository;
import com.cappucare.backend.repository.ProductoRepository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class MovimientoServiceTest {

    private static final String UUID = "11111111-2222-4333-8444-555555555555";

    @Mock
    private MovimientoRepository movimientoRepository;
    @Mock
    private ProductoRepository productoRepository;
    @InjectMocks
    private MovimientoService service;

    @AfterEach
    void limpiarContexto() {
        SecurityContextHolder.clearContext();
    }

    private static Producto producto() {
        return new Producto("CAP-201", "Cinturón", "desc", Categoria.PROTECCION,
                10, "Unidad", 2, "Vitrina", "Disponible", 1L);
    }

    private static MovimientoRequest request(String uuid) {
        return new MovimientoRequest("CAP-201", TipoMovimiento.SALIDA, 2,
                "Prueba unitaria", System.currentTimeMillis(), "Paz Morales", uuid);
    }

    @Test
    void clienteUuidDuplicadoNoVuelveATocarElStock() {
        Movimiento original = new Movimiento();
        original.setClienteUuid(UUID);
        original.setCantidad(2);
        when(movimientoRepository.findByClienteUuid(UUID)).thenReturn(Optional.of(original));

        MovimientoService.Resultado r = service.registrar(request(UUID));

        assertTrue(r.duplicado());
        assertSame(original, r.movimiento());
        verify(movimientoRepository, never()).save(any());
        verify(productoRepository, never()).ajustarStock(anyString(), anyInt());
    }

    @Test
    void salidaSinStockLanzaExcepcion() {
        when(movimientoRepository.findByClienteUuid(UUID)).thenReturn(Optional.empty());
        when(productoRepository.findById("CAP-201")).thenReturn(Optional.of(producto()));
        when(movimientoRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(productoRepository.ajustarStock("CAP-201", -2)).thenReturn(0);

        assertThrows(StockInsuficienteException.class, () -> service.registrar(request(UUID)));
    }

    @Test
    void adminPuedeAtribuirOperarioDelSimulador() {
        var auth = new UsernamePasswordAuthenticationToken(
                "admin", null, List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));
        auth.setDetails("Administrador Cappucare");
        SecurityContextHolder.getContext().setAuthentication(auth);

        when(movimientoRepository.findByClienteUuid(UUID)).thenReturn(Optional.empty());
        when(productoRepository.findById("CAP-201")).thenReturn(Optional.of(producto()));
        when(movimientoRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(productoRepository.ajustarStock("CAP-201", -2)).thenReturn(1);

        service.registrar(request(UUID));

        ArgumentCaptor<Movimiento> captor = ArgumentCaptor.forClass(Movimiento.class);
        verify(movimientoRepository).save(captor.capture());
        assertEquals("Paz Morales", captor.getValue().getUsuarioResponsable());
        assertEquals("Prueba unitaria", captor.getValue().getMotivo());
    }

    @Test
    void trabajadorNoPuedeSuplantarResponsable() {
        var auth = new UsernamePasswordAuthenticationToken(
                "trabajador", null, List.of(new SimpleGrantedAuthority("ROLE_TRABAJADOR")));
        auth.setDetails("Paz Morales");
        SecurityContextHolder.getContext().setAuthentication(auth);

        when(movimientoRepository.findByClienteUuid(UUID)).thenReturn(Optional.empty());
        when(productoRepository.findById("CAP-201")).thenReturn(Optional.of(producto()));
        when(movimientoRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        when(productoRepository.ajustarStock("CAP-201", -2)).thenReturn(1);

        MovimientoRequest req = new MovimientoRequest("CAP-201", TipoMovimiento.SALIDA, 2,
                "Prueba", System.currentTimeMillis(), "Carlos López", UUID);
        service.registrar(req);

        ArgumentCaptor<Movimiento> captor = ArgumentCaptor.forClass(Movimiento.class);
        verify(movimientoRepository).save(captor.capture());
        assertEquals("Paz Morales", captor.getValue().getUsuarioResponsable());
    }

    @Test
    void administradorVeTodoYTrabajadorSoloLoPropio() {
        when(movimientoRepository.findAll(any(org.springframework.data.domain.Sort.class)))
                .thenReturn(List.of(new Movimiento()));
        assertEquals(1, service.listarVisibles(true, "Paz Morales").size());

        when(movimientoRepository.findByUsuarioResponsableOrderByFechaHoraDesc("Paz Morales"))
                .thenReturn(List.of(new Movimiento()));
        assertEquals(1, service.listarVisibles(false, "Paz Morales").size());
        assertTrue(service.listarVisibles(false, " ").isEmpty());
        verify(movimientoRepository, times(1)).findAll(any(org.springframework.data.domain.Sort.class));
    }
}
