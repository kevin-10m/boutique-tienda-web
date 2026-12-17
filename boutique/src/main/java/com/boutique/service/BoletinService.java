package com.boutique.service;

import com.boutique.domain.BoletinSuscripcion;
import com.boutique.repository.BoletinSuscripcionRepository;
import java.time.LocalDateTime;
import java.util.Locale;
import java.util.Optional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
public class BoletinService {

    private final BoletinSuscripcionRepository boletinSuscripcionRepository;

    @Transactional
    public String suscribir(String correoRaw) {
        String correoNormalizado = correoRaw == null
                ? ""
                : correoRaw.trim().toLowerCase(Locale.ROOT);

        Optional<BoletinSuscripcion> existente = boletinSuscripcionRepository
                .findByCorreoIgnoreCase(correoNormalizado);

        if (existente.isPresent()) {
            BoletinSuscripcion suscripcion = existente.get();
            if (suscripcion.isActivo()) {
                return "Ese correo ya está suscrito a nuestro boletín.";
            }
            suscripcion.setActivo(true);
            suscripcion.setFechaSuscripcion(LocalDateTime.now());
            boletinSuscripcionRepository.save(suscripcion);
            log.info("Suscripción al boletín reactivada para {}", correoNormalizado);
            return "¡Bienvenido/a de nuevo! Tu suscripción al boletín fue reactivada.";
        }

        BoletinSuscripcion nueva = new BoletinSuscripcion();
        nueva.setCorreo(correoNormalizado);
        nueva.setFechaSuscripcion(LocalDateTime.now());
        nueva.setActivo(true);
        boletinSuscripcionRepository.save(nueva);

        log.info("Nueva suscripción al boletín registrada para {}", correoNormalizado);
        return "¡Listo! Te suscribiste al boletín de novedades y promociones.";
    }
}