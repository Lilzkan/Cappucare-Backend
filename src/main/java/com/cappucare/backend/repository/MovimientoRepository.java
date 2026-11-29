package com.cappucare.backend.repository;

import com.cappucare.backend.model.Movimiento;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface MovimientoRepository extends JpaRepository<Movimiento, Long> {
    Optional<Movimiento> findByClienteUuid(String clienteUuid);

    List<Movimiento> findByUsuarioResponsableOrderByFechaHoraDesc(String usuarioResponsable);
}
