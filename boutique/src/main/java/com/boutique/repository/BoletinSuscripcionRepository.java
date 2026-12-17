package com.boutique.repository;

import com.boutique.domain.BoletinSuscripcion;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BoletinSuscripcionRepository extends JpaRepository<BoletinSuscripcion, Long> {
    Optional<BoletinSuscripcion> findByCorreoIgnoreCase(String correo);
}