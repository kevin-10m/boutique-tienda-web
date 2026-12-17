package com.boutique;

import com.boutique.domain.BoletinSuscripcion;
import com.boutique.repository.BoletinSuscripcionRepository;
import com.boutique.service.BoletinService;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class BoletinServiceTest {

    @Mock
    private BoletinSuscripcionRepository boletinSuscripcionRepository;

    @InjectMocks
    private BoletinService boletinService;

    @Test
    void suscribirCorreoNuevoGuardaYConfirma() {
        when(boletinSuscripcionRepository.findByCorreoIgnoreCase("cliente@boutique.test"))
                .thenReturn(Optional.empty());
        when(boletinSuscripcionRepository.save(any(BoletinSuscripcion.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        String mensaje = boletinService.suscribir("  Cliente@Boutique.test ");

        assertEquals("¡Listo! Te suscribiste al boletín de novedades y promociones.", mensaje);
        verify(boletinSuscripcionRepository).save(any(BoletinSuscripcion.class));
    }

    @Test
    void suscribirCorreoYaActivoNoDuplica() {
        BoletinSuscripcion existente = new BoletinSuscripcion();
        existente.setCorreo("cliente@boutique.test");
        existente.setActivo(true);

        when(boletinSuscripcionRepository.findByCorreoIgnoreCase("cliente@boutique.test"))
                .thenReturn(Optional.of(existente));

        String mensaje = boletinService.suscribir("cliente@boutique.test");

        assertTrue(mensaje.contains("ya está suscrito"));
        verify(boletinSuscripcionRepository, never()).save(any());
    }
}