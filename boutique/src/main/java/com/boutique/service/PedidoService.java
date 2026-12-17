package com.boutique.service;

import com.boutique.domain.EstadoPedido;
import com.boutique.domain.Pedido;
import com.boutique.repository.PedidoRepository;
import com.boutique.repository.ProductoRepository;
import com.boutique.repository.VarianteRepository;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PedidoService {
    /** Estados desde los que el administrador puede cancelar, según EstadoPedido.getSiguientes(). */
    private static final Set<EstadoPedido> ESTADOS_CANCELABLES_ADMIN = Arrays.stream(EstadoPedido.values())
            .filter(e -> e.getSiguientes().contains(EstadoPedido.CANCELADO))
            .collect(Collectors.toUnmodifiableSet());

    private final PedidoRepository pedidos;
    private final VarianteRepository variantes;
    private final ProductoRepository productos;

    public Pedido buscarDeClienta(String correo, String numero) {
        return pedidos.findByNumeroAndClientaCorreo(numero, correo)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado."));
    }

    public List<Pedido> listarDeClienta(String correo) {
        return pedidos.findByClientaCorreoOrderByFechaDesc(correo);
    }

    public List<Pedido> listarTodos() {
        return pedidos.findAllByOrderByFechaDesc();
    }

    public Map<EstadoPedido, Long> contarPorEstado() {
        var conteo = new EnumMap<EstadoPedido, Long>(EstadoPedido.class);
        for (var estado : EstadoPedido.values()) {
            conteo.put(estado, pedidos.countByEstado(estado));
        }
        return conteo;
    }

    /** Avanza el pedido solo a un estado permitido y devuelve el inventario si se cancela. */
    @Transactional
    public void cambiarEstado(Long id, EstadoPedido nuevo) {
        var pedido = pedidos.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Pedido no encontrado."));
        if (!pedido.getEstado().getSiguientes().contains(nuevo)) {
            throw new IllegalArgumentException("Ese cambio de estado no está permitido.");
        }
        if (nuevo != EstadoPedido.CANCELADO) {
            pedido.setEstado(nuevo);
            return;
        }
        if (!cancelar(pedido, ESTADOS_CANCELABLES_ADMIN)) {
            throw new IllegalArgumentException("Ese cambio de estado no está permitido.");
        }
    }

    /**
     * HU-23: la clienta solo puede cancelar sus propios pedidos y solo mientras siguen
     * pendientes de verificación. Un pedido pagado, enviado o entregado ya no se cancela
     * desde la tienda, porque requiere un reembolso que gestiona el administrador.
     */
    @Transactional
    public void cancelarDeClienta(String correo, String numero) {
        var pedido = buscarDeClienta(correo, numero);
        if (!cancelar(pedido, Set.of(EstadoPedido.PENDIENTE_VERIFICACION))) {
            throw new IllegalStateException("Solo se pueden cancelar pedidos pendientes de verificación.");
        }
    }

    /** Marca el pedido como cancelado y devuelve cada unidad a su variante y a su producto. */
    private boolean cancelar(Pedido pedido, Set<EstadoPedido> permitidos) {
        if (pedidos.marcarCancelado(pedido.getId(), permitidos) == 0) {
            return false;
        }
        for (var detalle : pedido.getDetalles()) {
            var variante = detalle.getVariante();
            variantes.reponer(variante.getId(), detalle.getCantidad());
            productos.reponer(variante.getProducto().getIdProducto(), detalle.getCantidad());
        }
        return true;
    }
}
