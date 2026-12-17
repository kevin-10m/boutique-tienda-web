package com.boutique;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.boutique.domain.*;
import com.boutique.repository.*;
import com.boutique.service.CompraService;
import com.boutique.service.PedidoService;
import com.boutique.service.ReporteService;
import java.time.LocalDate;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

/** Pruebas de HU-23 (cancelar pedidos), HU-29 (reportes) y de las restricciones por rol. */
@SpringBootTest
@AutoConfigureMockMvc
class PedidosReportesTests {
    private static final String ANA = "ana@boutique.test";
    private static final String LUCIA = "lucia@boutique.test";

    @Autowired private MockMvc mvc;
    @Autowired private CompraService compras;
    @Autowired private PedidoService pedidoService;
    @Autowired private ReporteService reportes;
    @Autowired private ClientaRepository clientas;
    @Autowired private CategoriaRepository categorias;
    @Autowired private ProductoRepository productos;
    @Autowired private VarianteRepository variantes;
    @Autowired private LineaCarritoRepository lineas;
    @Autowired private CuponRepository cupones;
    @Autowired private PedidoRepository pedidos;

    private Variante variante;

    @BeforeEach
    void prepararDatos() {
        pedidos.deleteAll();
        lineas.deleteAll();
        cupones.deleteAll();
        variantes.deleteAll();
        productos.deleteAll();
        categorias.deleteAll();
        clientas.deleteAll();

        crearClienta(ANA);
        crearClienta(LUCIA);

        var categoria = new Categoria();
        categoria.setNombre("Vestidos");
        categorias.save(categoria);

        var producto = new Producto();
        producto.setNombre("Vestido de prueba");
        producto.setDescripcion("Descripción");
        producto.setPrecio(50000d);
        producto.setExistencias(10);
        producto.setCategoria(categoria);
        productos.save(producto);

        variante = new Variante();
        variante.setProducto(producto);
        variante.setTalla("M");
        variante.setColor("Negro");
        variante.setExistencias(10);
        variantes.save(variante);
    }

    private void crearClienta(String correo) {
        var clienta = new Clienta();
        clienta.setCorreo(correo);
        clienta.setClaveHash("hash");
        clientas.save(clienta);
    }

    /** Compra 2 unidades. SINPE deja el pedido pendiente; tarjeta lo deja pagado. */
    private Pedido comprar(String correo, MetodoPago metodo) {
        var linea = new LineaCarrito();
        linea.setClienta(clientas.findByCorreo(correo).orElseThrow());
        linea.setVariante(variante);
        linea.setCantidad(2);
        lineas.save(linea);

        var datos = new CheckoutForm();
        datos.setNombre("Clienta");
        datos.setTelefono("88881234");
        datos.setEntrega(Entrega.RETIRO);
        datos.setMetodoPago(metodo);
        datos.setComprobante("123456789");
        datos.setNumeroTarjeta("4242 4242 4242 4242");
        datos.setVencimientoTarjeta("12/40");
        datos.setCvv("123");
        return compras.confirmar(correo, datos, null);
    }

    private int existenciasVariante() {
        return variantes.findById(variante.getId()).orElseThrow().getExistencias();
    }

    private int existenciasProducto() {
        return productos.findById(variante.getProducto().getIdProducto()).orElseThrow().getExistencias();
    }

    // ---------- HU-23: cancelar pedidos pendientes ----------

    @Test
    void clientaCancelaPedidoPendienteYVuelveElInventario() {
        var pedido = comprar(ANA, MetodoPago.SINPE);
        assertThat(existenciasVariante()).isEqualTo(8);

        pedidoService.cancelarDeClienta(ANA, pedido.getNumero());

        assertThat(pedidos.findById(pedido.getId()).orElseThrow().getEstado()).isEqualTo(EstadoPedido.CANCELADO);
        assertThat(existenciasVariante()).isEqualTo(10);
        assertThat(existenciasProducto()).isEqualTo(10);
    }

    @Test
    void noSeCancelaUnPedidoYaPagado() {
        var pedido = comprar(ANA, MetodoPago.TARJETA);

        assertThatThrownBy(() -> pedidoService.cancelarDeClienta(ANA, pedido.getNumero()))
                .isInstanceOf(IllegalStateException.class);

        assertThat(pedidos.findById(pedido.getId()).orElseThrow().getEstado()).isEqualTo(EstadoPedido.PAGADO);
        assertThat(existenciasVariante()).isEqualTo(8);
    }

    @Test
    void unaClientaNoPuedeCancelarElPedidoDeOtra() {
        var pedido = comprar(ANA, MetodoPago.SINPE);

        assertThatThrownBy(() -> pedidoService.cancelarDeClienta(LUCIA, pedido.getNumero()))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(pedidos.findById(pedido.getId()).orElseThrow().getEstado())
                .isEqualTo(EstadoPedido.PENDIENTE_VERIFICACION);
    }

    @Test
    void cancelarDosVecesNoDevuelveElInventarioDosVeces() {
        var pedido = comprar(ANA, MetodoPago.SINPE);
        pedidoService.cancelarDeClienta(ANA, pedido.getNumero());

        assertThatThrownBy(() -> pedidoService.cancelarDeClienta(ANA, pedido.getNumero()))
                .isInstanceOf(IllegalStateException.class);
        assertThatThrownBy(() -> pedidoService.cambiarEstado(pedido.getId(), EstadoPedido.CANCELADO))
                .isInstanceOf(IllegalArgumentException.class);

        assertThat(existenciasVariante()).isEqualTo(10);
    }

    @Test
    @WithMockUser(username = ANA, roles = "CLIENTA")
    void botonDeCancelarDesdeLaWeb() throws Exception {
        var pedido = comprar(ANA, MetodoPago.SINPE);

        mvc.perform(get("/pedidos/" + pedido.getNumero()))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("CANCELAR PEDIDO")));

        mvc.perform(post("/pedidos/" + pedido.getNumero() + "/cancelar").with(csrf()))
                .andExpect(redirectedUrl("/pedidos/" + pedido.getNumero()))
                .andExpect(flash().attributeExists("mensaje"));

        mvc.perform(get("/pedidos/" + pedido.getNumero()))
                .andExpect(content().string(Matchers.not(Matchers.containsString("CANCELAR PEDIDO"))));
    }

    @Test
    @WithMockUser(username = LUCIA, roles = "CLIENTA")
    void cancelarPedidoAjenoDesdeLaWebNoHaceNada() throws Exception {
        var pedido = comprar(ANA, MetodoPago.SINPE);

        mvc.perform(post("/pedidos/" + pedido.getNumero() + "/cancelar").with(csrf()))
                .andExpect(redirectedUrl("/cuenta"));

        assertThat(pedidos.findById(pedido.getId()).orElseThrow().getEstado())
                .isEqualTo(EstadoPedido.PENDIENTE_VERIFICACION);
    }

    @Test
    void cancelarSinSesionPideIniciarSesion() throws Exception {
        var pedido = comprar(ANA, MetodoPago.SINPE);

        mvc.perform(post("/pedidos/" + pedido.getNumero() + "/cancelar").with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta"));

        assertThat(existenciasVariante()).isEqualTo(8);
    }

    // ---------- HU-29: reportes de ventas ----------

    @Test
    void reporteSoloSumaPedidosConPagoConfirmado() {
        var pagado = comprar(ANA, MetodoPago.TARJETA);
        comprar(ANA, MetodoPago.SINPE);
        var cancelado = comprar(LUCIA, MetodoPago.SINPE);
        pedidoService.cancelarDeClienta(LUCIA, cancelado.getNumero());

        var hoy = LocalDate.now();
        var reporte = reportes.generar(hoy.minusDays(6), hoy);

        assertThat(reporte.pedidosVendidos()).isEqualTo(1);
        assertThat(reporte.totalVendido()).isEqualByComparingTo(pagado.getTotal());
        assertThat(reporte.ticketPromedio()).isEqualByComparingTo(pagado.getTotal());
        assertThat(reporte.unidadesVendidas()).isEqualTo(2);
        assertThat(reporte.pedidosPendientes()).isEqualTo(1);
        assertThat(reporte.pedidosCancelados()).isEqualTo(1);
        assertThat(reporte.ventasPorDia()).hasSize(7);
        assertThat(reporte.ventasPorDia().get(hoy)).isEqualByComparingTo(pagado.getTotal());
        assertThat(reporte.ventasPorCategoria()).containsOnlyKeys("Vestidos");
        assertThat(reporte.productosMasVendidos()).singleElement()
                .satisfies(p -> assertThat(p.unidades()).isEqualTo(2));
        assertThat(reporte.pedidos()).hasSize(3);
    }

    @Test
    void reporteExcluyePedidosFueraDelRango() {
        comprar(ANA, MetodoPago.TARJETA);
        var ayer = LocalDate.now().minusDays(1);

        var reporte = reportes.generar(ayer.minusDays(5), ayer);

        assertThat(reporte.isSinPedidos()).isTrue();
        assertThat(reporte.totalVendido()).isEqualByComparingTo("0");
    }

    @Test
    void rangoDeFechasInvalidoSeRechaza() {
        var hoy = LocalDate.now();
        assertThatThrownBy(() -> reportes.generar(hoy, hoy.minusDays(1)))
                .hasMessageContaining("posterior");
        assertThatThrownBy(() -> reportes.generar(hoy.minusYears(2), hoy))
                .hasMessageContaining("un año");
    }

    @Test
    void csvEscapaComillasYFormulas() {
        var pedido = comprar(ANA, MetodoPago.TARJETA);
        var guardado = pedidos.findById(pedido.getId()).orElseThrow();
        guardado.setNombre("=HYPERLINK(\"x\")");
        pedidos.save(guardado);

        var csv = reportes.exportarCsv(reportes.generar(LocalDate.now(), LocalDate.now()));

        assertThat(csv).contains("\"'=HYPERLINK(\"\"x\"\")\"");
        assertThat(csv).contains(pedido.getNumero());
    }

    // ---------- Restricciones de acceso por rol ----------

    @Test
    void reportesSinSesionRedirigenAlLogin() throws Exception {
        mvc.perform(get("/admin/reportes"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/cuenta"));
    }

    @Test
    @WithMockUser(username = ANA, roles = "CLIENTA")
    void unaClientaNoEntraALosReportesNiAlPanel() throws Exception {
        mvc.perform(get("/admin/reportes")).andExpect(status().isForbidden());
        mvc.perform(get("/admin/reportes/ventas.csv?desde=2026-01-01&hasta=2026-01-31")).andExpect(status().isForbidden());
        mvc.perform(get("/admin/pedidos")).andExpect(status().isForbidden());
        mvc.perform(get("/admin/productos")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(username = "admin@boutique.test", roles = "ADMIN")
    void elAdministradorVeLosReportesYDescargaElCsv() throws Exception {
        comprar(ANA, MetodoPago.TARJETA);
        var hoy = LocalDate.now();

        mvc.perform(get("/admin/reportes"))
                .andExpect(status().isOk())
                .andExpect(view().name("admin/reportes"))
                .andExpect(content().string(Matchers.containsString("graficoDias")));

        mvc.perform(get("/admin/reportes/ventas.csv").param("desde", hoy.toString()).param("hasta", hoy.toString()))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", Matchers.containsString("attachment")))
                .andExpect(content().contentTypeCompatibleWith("text/csv"));
    }

    @Test
    @WithMockUser(username = "admin@boutique.test", roles = "ADMIN")
    void fechaMalEscritaVuelveAlReportePorDefecto() throws Exception {
        mvc.perform(get("/admin/reportes").param("desde", "no-es-fecha"))
                .andExpect(redirectedUrl("/admin/reportes"));
        mvc.perform(get("/admin/reportes").param("desde", "2026-12-10").param("hasta", "2026-12-01"))
                .andExpect(status().isOk())
                .andExpect(model().attributeExists("errorReporte"));
    }
}
