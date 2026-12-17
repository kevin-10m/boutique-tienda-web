package com.boutique.controller;

import com.boutique.domain.EstadoPedido;
import com.boutique.service.PedidoService;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
@RequestMapping("/pedidos")
public class PedidoController {
    private final PedidoService pedidos;

    @GetMapping("/{numero}/confirmado")
    public String confirmado(@PathVariable String numero, Principal clienta, Model model) {
        model.addAttribute("pedido", pedidos.buscarDeClienta(clienta.getName(), numero));
        return "pedido-confirmado";
    }

    @GetMapping("/{numero}")
    public String detalle(@PathVariable String numero, Principal clienta, Model model) {
        model.addAttribute("pedido", pedidos.buscarDeClienta(clienta.getName(), numero));
        model.addAttribute("pasos", List.of(EstadoPedido.PENDIENTE_VERIFICACION, EstadoPedido.PAGADO,
                EstadoPedido.ENVIADO, EstadoPedido.ENTREGADO));
        return "pedido-detalle";
    }

    /** HU-23: cancela un pedido propio que sigue pendiente y devuelve el inventario. */
    @PostMapping("/{numero}/cancelar")
    public String cancelar(@PathVariable String numero, Principal clienta, RedirectAttributes mensajes) {
        try {
            pedidos.cancelarDeClienta(clienta.getName(), numero);
            mensajes.addFlashAttribute("mensaje", "Tu pedido fue cancelado. Si ya enviaste el SINPE, te contactaremos para devolverte el dinero.");
        } catch (IllegalStateException error) {
            mensajes.addFlashAttribute("errorPedido", error.getMessage());
        }
        return "redirect:/pedidos/" + numero;
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public String noEncontrado() {
        return "redirect:/cuenta";
    }
}
