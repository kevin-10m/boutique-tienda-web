package com.boutique.controller;

import com.boutique.service.BoletinService;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class BoletinController {

    private final BoletinService boletinService;

    @GetMapping("/boletin")
    public String redirigirBoletin() {
        return "redirect:/#boletin";
    }

    @PostMapping("/boletin")
    public String suscribir(
            @RequestParam("correo")
            @NotBlank(message = "Ingresá tu correo electrónico.")
            @Email(message = "Ingresá un correo electrónico válido.")
            @Size(max = 150, message = "El correo no puede superar los 150 caracteres.")
            String correo,
            RedirectAttributes redirectAttributes
    ) {
        String mensaje = boletinService.suscribir(correo);
        redirectAttributes.addFlashAttribute("boletinMensaje", mensaje);
        return "redirect:/#boletin";
    }
}