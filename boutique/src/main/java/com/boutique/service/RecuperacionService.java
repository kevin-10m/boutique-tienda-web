package com.boutique.service;

import com.boutique.repository.ClientaRepository;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.HexFormat;
import java.util.Locale;
import lombok.RequiredArgsConstructor;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class RecuperacionService {
    private final ClientaRepository clientas;
    private final PasswordEncoder encoder;
    private final ApplicationEventPublisher eventos;
    private final SecureRandom aleatorio = new SecureRandom();

    public record Solicitud(String correo, String codigo) {}

    @Transactional
    public void solicitar(String correo) {
        var cuenta = clientas.bloquearPorCorreo(correo.strip().toLowerCase(Locale.ROOT));
        if (cuenta == null || !"CLIENTA".equals(cuenta.getRol())) return;
        var ahora = Instant.now();
        // Esperar un minuto entre envíos a la misma cuenta.
        if (cuenta.getRecuperacionHasta() != null &&
                cuenta.getRecuperacionHasta().isAfter(ahora.plusSeconds(840))) return;
        byte[] bytes = new byte[32];
        aleatorio.nextBytes(bytes);
        String codigo = HexFormat.of().formatHex(bytes);
        cuenta.setRecuperacionHash(hash(codigo));
        cuenta.setRecuperacionHasta(ahora.plusSeconds(900));
        eventos.publishEvent(new Solicitud(cuenta.getCorreo(), codigo));
    }

    @Transactional
    public boolean cambiar(String codigo, String clave) {
        if (codigo == null || !codigo.matches("[a-f0-9]{64}") || clave == null ||
                clave.isBlank() || clave.length() < 8 || clave.getBytes(StandardCharsets.UTF_8).length > 72) {
            return false;
        }
        var cuenta = clientas.findByRecuperacionHash(hash(codigo)).orElse(null);
        if (cuenta == null || !"CLIENTA".equals(cuenta.getRol()) ||
                cuenta.getRecuperacionHasta() == null || !cuenta.getRecuperacionHasta().isAfter(Instant.now())) {
            return false;
        }
        cuenta.setClaveHash(encoder.encode(clave));
        cuenta.setRecuperacionHash(null);
        cuenta.setRecuperacionHasta(null);
        return true;
    }

    private String hash(String codigo) {
        try {
            return HexFormat.of().formatHex(java.security.MessageDigest.getInstance("SHA-256")
                    .digest(codigo.getBytes(StandardCharsets.UTF_8)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
