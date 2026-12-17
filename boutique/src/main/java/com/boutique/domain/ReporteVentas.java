package com.boutique.domain;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * HU-29: resultado del reporte de ventas de un rango de fechas.
 * Una venta es un pedido con pago confirmado (pagado, enviado o entregado).
 */
public record ReporteVentas(
        LocalDate desde,
        LocalDate hasta,
        BigDecimal totalVendido,
        long pedidosVendidos,
        BigDecimal ticketPromedio,
        long unidadesVendidas,
        long pedidosPendientes,
        long pedidosCancelados,
        Map<LocalDate, BigDecimal> ventasPorDia,
        Map<String, BigDecimal> ventasPorCategoria,
        Map<EstadoPedido, Long> pedidosPorEstado,
        List<ProductoVendido> productosMasVendidos,
        List<Pedido> pedidos) {

    public record ProductoVendido(String nombre, long unidades, BigDecimal monto) {
    }

    public boolean isSinPedidos() {
        return pedidos.isEmpty();
    }
}
