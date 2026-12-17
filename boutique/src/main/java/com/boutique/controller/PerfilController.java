package com.boutique.controller;

import com.boutique.domain.PerfilForm;
import com.boutique.service.ClientaService;
import jakarta.validation.Valid;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;

@Controller
@RequiredArgsConstructor
@RequestMapping("/cuenta/perfil")
public class PerfilController {
    private final ClientaService clientas;

    @ModelAttribute("provincias")
    public List<String> provincias() {
        return CheckoutController.PROVINCIAS;
    }

    @GetMapping
    public String editar(Principal usuario, Model model) {
        model.addAttribute("datos", PerfilForm.de(clientas.buscar(usuario.getName())));
        return "perfil";
    }

    @PostMapping
    public String guardar(Principal usuario, @Valid @ModelAttribute("datos") PerfilForm datos,
                          BindingResult errores) {
        if (datos.provincia() == null || !provincias().contains(datos.provincia())) {
            errores.rejectValue("provincia", "invalida");
        }
        if (errores.hasErrors()) return "perfil";
        clientas.actualizarPerfil(usuario.getName(), datos);
        return "redirect:/cuenta?actualizada";
    }
}
