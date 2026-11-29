package com.cappucare.backend.repository;

import com.cappucare.backend.model.Producto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductoRepository extends JpaRepository<Producto, String> {

    /** Devuelve 1 si se aplicó; 0 si el producto no existe o el stock quedaría negativo. */
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query(value = "UPDATE productos SET cantidad_disponible = cantidad_disponible + :delta, "
            + "version = version + 1 WHERE id = :id AND cantidad_disponible + :delta >= 0",
            nativeQuery = true)
    int ajustarStock(@Param("id") String id, @Param("delta") int delta);
}
