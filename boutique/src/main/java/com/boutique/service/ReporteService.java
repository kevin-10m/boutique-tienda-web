package com.boutique.service;

import com.boutique.domain.DetallePedido;
import com.boutique.domain.Entrega;
import com.boutique.domain.EstadoPedido;
import com.boutique.domain.Pedido;
import com.boutique.domain.ReporteVentas;
import com.boutique.domain.ReporteVentas.ProductoVendido;
import com.boutique.repository.PedidoRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** HU-29: arma los reportes de ventas que el administrador consulta y descarga. */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ReporteService {
    /** Estados en los que el pago ya fue confirmado y el pedido cuenta como venta. */
    public static final Set<EstadoPedido> ESTADOS_VENDIDOS =
            EnumSet.of(EstadoPedido.PAGADO, EstadoPedido.ENVIADO, EstadoPedido.ENTREGADO);

    /** Rango máximo para que el gráfico diario siga siendo legible. */
    public static final int DIAS_MAXIMOS = 366;

    private static final int TOP_PRODUCTOS = 5;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final PedidoRepository pedidos;

    public ReporteVentas generar(LocalDate desde, LocalDate hasta) {
        validarRango(desde, hasta);
        var delRango = pedidos.buscarParaReporte(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay());
        var vendidos = delRango.stream().filter(p -> ESTADOS_VENDIDOS.contains(p.getEstado())).toList();
        var detallesVendidos = vendidos.stream().flatMap(p -> p.getDetalles().stream()).toList();

        var total = sumar(vendidos.stream().map(Pedido::getTotal).toList());
        var promedio = vendidos.isEmpty() ? BigDecimal.ZERO
                : total.divide(BigDecimal.valueOf(vendidos.size()), 0, RoundingMode.HALF_UP);

        var porEstado = new EnumMap<EstadoPedido, Long>(EstadoPedido.class);
        for (var estado : EstadoPedido.values()) {
            porEstado.put(estado, delRango.stream().filter(p -> p.getEstado() == estado).count());
        }

        return new ReporteVentas(
                desde,
                hasta,
                total,
                vendidos.size(),
                promedio,
                detallesVendidos.stream().mapToLong(DetallePedido::getCantidad).sum(),
                porEstado.get(EstadoPedido.PENDIENTE_VERIFICACION),
                porEstado.get(EstadoPedido.CANCELADO),
                ventasPorDia(vendidos, desde, hasta),
                ventasPorCategoria(detallesVendidos),
                porEstado,
                productosMasVendidos(detallesVendidos),
                delRango.reversed());
    }

    /** CSV con un pedido por fila, listo para abrir en Excel. */
    public String exportarCsv(ReporteVentas reporte) {
        var csv = new StringBuilder("\uFEFF");
        csv.append("Numero;Fecha;Clienta;Correo;Estado;Metodo de pago;Entrega;Subtotal;Descuento;Envio;Total\r\n");
        for (var p : reporte.pedidos()) {
            csv.append(String.join(";",
                    campo(p.getNumero()),
                    campo(p.getFecha().format(FORMATO_FECHA)),
                    campo(p.getNombre()),
                    campo(p.getClienta().getCorreo()),
                    campo(p.getEstado().getEtiqueta()),
                    campo(p.getMetodoPago().getEtiqueta()),
                    campo(p.getEntrega() == Entrega.RETIRO ? "Retiro en tienda" : "Envío a domicilio"),
                    p.getSubtotal().toPlainString(),
                    p.getDescuento().toPlainString(),
                    p.getEnvio().toPlainString(),
                    p.getTotal().toPlainString()));
            csv.append("\r\n");
        }
        return csv.toString();
    }

    private void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde == null || hasta == null) {
            throw new IllegalArgumentException("Indicá la fecha inicial y la final.");
        }
        if (desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha inicial no puede ser posterior a la final.");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) >= DIAS_MAXIMOS) {
            throw new IllegalArgumentException("El rango máximo del reporte es de un año.");
        }
    }

    /** Incluye los días sin ventas en cero, para que la línea del gráfico no salte fechas. */
    private Map<LocalDate, BigDecimal> ventasPorDia(List<Pedido> vendidos, LocalDate desde, LocalDate hasta) {
        var porDia = new LinkedHashMap<LocalDate, BigDecimal>();
        for (var dia = desde; !dia.isAfter(hasta); dia = dia.plusDays(1)) {
            porDia.put(dia, BigDecimal.ZERO);
        }
        vendidos.forEach(p -> porDia.merge(p.getFecha().toLocalDate(), p.getTotal(), BigDecimal::add));
        return porDia;
    }

    /** Monto de productos vendidos por categoría, antes de descuentos y envío. */
    private Map<String, BigDecimal> ventasPorCategoria(List<DetallePedido> detalles) {
        return detalles.stream()
                .collect(Collectors.groupingBy(
                        d -> d.getVariante().getProducto().getCategoria().getNombre(),
                        Collectors.reducing(BigDecimal.ZERO, DetallePedido::getImporte, BigDecimal::add)))
                .entrySet().stream()
                .sorted(Map.Entry.<String, BigDecimal>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue, (a, b) -> a, LinkedHashMap::new));
    }

    /** Agrupa por el nombre guardado en el pedido, que no cambia si luego se edita el producto. */
    private List<ProductoVendido> productosMasVendidos(List<DetallePedido> detalles) {
        return detalles.stream()
                .collect(Collectors.groupingBy(DetallePedido::getNombreProducto, LinkedHashMap::new, Collectors.toList()))
                .entrySet().stream()
                .map(e -> new ProductoVendido(e.getKey(),
                        e.getValue().stream().mapToLong(DetallePedido::getCantidad).sum(),
                        sumar(e.getValue().stream().map(DetallePedido::getImporte).toList())))
                .sorted(Comparator.comparingLong(ProductoVendido::unidades).reversed()
                        .thenComparing(ProductoVendido::monto, Comparator.reverseOrder()))
                .limit(TOP_PRODUCTOS)
                .toList();
    }

    private BigDecimal sumar(List<BigDecimal> montos) {
        return montos.stream().reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** Escapa comillas y evita que Excel interprete un texto como fórmula. */
    private String campo(String valor) {
        if (valor == null) {
            return "\"\"";
        }
        var limpio = valor.replace("\"", "\"\"");
        if (!limpio.isEmpty() && "=+-@\t\r".indexOf(limpio.charAt(0)) >= 0) {
            limpio = "'" + limpio;
        }
        return "\"" + limpio + "\"";
    }
}
