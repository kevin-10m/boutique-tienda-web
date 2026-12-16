package com.boutique.repository;

import com.boutique.domain.Deseo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeseoRepository extends JpaRepository<Deseo, Long> {
    List<Deseo> findByClientaCorreoOrderByIdDesc(String correo);
    boolean existsByClientaCorreoAndProductoIdProducto(String correo, Integer id);
    void deleteByClientaCorreoAndProductoIdProducto(String correo, Integer id);
}
