package com.boutique.service;

import com.boutique.domain.*;
import com.boutique.repository.*;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DeseoService {
    private final DeseoRepository deseos;
    private final ProductoRepository productos;
    private final ClientaRepository clientas;
    private final CarritoService carrito;

    public record Prenda(Producto producto, List<Variante> opciones) {}

    public List<Prenda> listar(String correo) {
        return deseos.findByClientaCorreoOrderByIdDesc(correo).stream()
                .map(Deseo::getProducto)
                .map(p -> new Prenda(p, Boolean.TRUE.equals(p.getActivo()) && p.getExistencias() > 0
                        ? carrito.opciones(p.getIdProducto()).stream().filter(v -> v.getExistencias() > 0).toList()
                        : List.of()))
                .toList();
    }

    public boolean guardado(String correo, Integer id) {
        return deseos.existsByClientaCorreoAndProductoIdProducto(correo, id);
    }

    @Transactional
    public boolean guardar(String correo, Integer id) {
        var clienta = clientas.bloquearPorCorreo(correo);
        var producto = productos.findById(id).filter(p -> Boolean.TRUE.equals(p.getActivo()));
        if (producto.isEmpty()) return false;
        if (!guardado(correo, id)) {
            var deseo = new Deseo();
            deseo.setClienta(clienta);
            deseo.setProducto(producto.get());
            deseos.save(deseo);
        }
        return true;
    }

    @Transactional
    public void quitar(String correo, Integer id) {
        deseos.deleteByClientaCorreoAndProductoIdProducto(correo, id);
    }
}
