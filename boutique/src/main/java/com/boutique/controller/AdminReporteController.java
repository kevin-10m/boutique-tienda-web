package com.boutique.controller;

import com.boutique.domain.EstadoPedido;
import com.boutique.domain.ReporteVentas;
import com.boutique.service.ReporteService;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/** HU-29: reportes de ventas. Solo el administrador entra, por la regla /admin/** de SeguridadConfig. */
@Controller
@RequiredArgsConstructor
@RequestMapping("/admin/reportes")
public class AdminReporteController {
    private static final int DIAS_POR_DEFECTO = 30;
    private static final DateTimeFormatter FORMATO_DIA = DateTimeFormatter.ofPattern("dd/MM");

    private final ReporteService reportes;

    /** Botón de acceso rápido a un rango de fechas común. */
    public record RangoRapido(String etiqueta, LocalDate desde, LocalDate hasta) {
    }

    @GetMapping
    public String reporte(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                          Model model) {
        var hoy = LocalDate.now();
        var fin = hasta != null ? hasta : hoy;
        var inicio = desde != null ? desde : fin.minusDays(DIAS_POR_DEFECTO - 1);
        ReporteVentas reporte;
        try {
            reporte = reportes.generar(inicio, fin);
        } catch (IllegalArgumentException error) {
            model.addAttribute("errorReporte", error.getMessage());
            reporte = reportes.generar(hoy.minusDays(DIAS_POR_DEFECTO - 1), hoy);
        }

        model.addAttribute("reporte", reporte);
        model.addAttribute("hoy", hoy);
        model.addAttribute("rapidos", List.of(
                new RangoRapido("Últimos 7 días", hoy.minusDays(6), hoy),
                new RangoRapido("Últimos 30 días", hoy.minusDays(DIAS_POR_DEFECTO - 1), hoy),
                new RangoRapido("Este mes", hoy.withDayOfMonth(1), hoy),
                new RangoRapido("Este año", hoy.withDayOfYear(1), hoy)));

        // Datos para Chart.js: listas simples que Thymeleaf convierte a JavaScript.
        model.addAttribute("diasEtiquetas", reporte.ventasPorDia().keySet().stream().map(FORMATO_DIA::format).toList());
        model.addAttribute("diasMontos", reporte.ventasPorDia().values().stream().toList());
        model.addAttribute("categoriasEtiquetas", reporte.ventasPorCategoria().keySet().stream().toList());
        model.addAttribute("categoriasMontos", reporte.ventasPorCategoria().values().stream().toList());
        model.addAttribute("estadosEtiquetas", Arrays.stream(EstadoPedido.values()).map(EstadoPedido::getEtiqueta).toList());
        model.addAttribute("estadosConteo", reporte.pedidosPorEstado().values().stream().toList());
        return "admin/reportes";
    }

    @GetMapping("/ventas.csv")
    public ResponseEntity<byte[]> descargar(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta) {
        var reporte = reportes.generar(desde, hasta);
        var nombre = "ventas_%s_%s.csv".formatted(desde, hasta);
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(nombre).build().toString())
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(reportes.exportarCsv(reporte).getBytes(StandardCharsets.UTF_8));
    }

    /** Fechas mal escritas en la URL o un rango inválido al descargar: se vuelve al reporte por defecto. */
    @ExceptionHandler({MethodArgumentTypeMismatchException.class, IllegalArgumentException.class})
    public String fechaInvalida() {
        return "redirect:/admin/reportes";
    }
}
