package com.boutique.controller;

import com.boutique.service.DeseoService;
import java.security.Principal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cuenta/deseos")
public class DeseoController {
    private final DeseoService deseos;

    @GetMapping
    public String lista(Principal usuario, Model model) {
        model.addAttribute("prendas", deseos.listar(usuario.getName()));
        return "deseos";
    }

    @PostMapping("/{id}")
    public String guardar(Principal usuario, @PathVariable Integer id) {
        return deseos.guardar(usuario.getName(), id)
                ? "redirect:/cuenta/deseos?guardado" : "redirect:/cuenta/deseos?inactivo";
    }

    @PostMapping("/{id}/quitar")
    public String quitar(Principal usuario, @PathVariable Integer id) {
        deseos.quitar(usuario.getName(), id);
        return "redirect:/cuenta/deseos";
    }
}
