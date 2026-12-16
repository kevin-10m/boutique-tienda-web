package com.boutique.controller;

import com.boutique.service.RecuperacionService;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/auth")
public class RecuperacionController {
    private final RecuperacionService recuperacion;

    public record Correo(@NotBlank @Email @Size(max = 254) String correo) {}

    @GetMapping("/recuperar")
    public String solicitar() {
        return "recuperar";
    }

    @PostMapping("/recuperar")
    public String enviar(@Valid @ModelAttribute Correo datos, BindingResult resultado) {
        if (resultado.hasErrors()) return "redirect:/auth/recuperar?error";
        recuperacion.solicitar(datos.correo());
        return "redirect:/auth/recuperar?solicitado";
    }

    @GetMapping("/restablecer")
    public String formulario(@RequestParam(defaultValue = "") String codigo, Model model,
                             HttpServletResponse respuesta) {
        respuesta.setHeader("Referrer-Policy", "no-referrer");
        if (!codigo.matches("[a-f0-9]{64}")) return "redirect:/auth/recuperar?invalido";
        model.addAttribute("codigo", codigo);
        return "restablecer";
    }

    @PostMapping("/restablecer")
    public String cambiar(@RequestParam String codigo, @RequestParam String clave,
                          @RequestParam String confirmar, Model model, HttpServletResponse respuesta) {
        if (!clave.equals(confirmar) || clave.isBlank() || clave.length() < 8 ||
                clave.getBytes(StandardCharsets.UTF_8).length > 72) {
            model.addAttribute("error", true);
            return formulario(codigo, model, respuesta);
        }
        return recuperacion.cambiar(codigo, clave)
                ? "redirect:/cuenta?restablecida" : "redirect:/auth/recuperar?invalido";
    }
}
