// HU-29: gráficos de los reportes de ventas con Chart.js (tecnología investigada).
// Los datos llegan desde el controlador en la variable global datosReporte.
(function () {
    if (typeof Chart === 'undefined' || !document.getElementById('graficoDias')) {
        return;
    }

    const COLOR = '#a8573f';          // terracota de la marca, validado contra fondo blanco
        const TEXTO = '#3f362f';
    const REJILLA = '#ece5de';

    const colones = new Intl.NumberFormat('es-CR', {
        style: 'currency', currency: 'CRC', maximumFractionDigits: 0
    });
    const compacto = new Intl.NumberFormat('es-CR', { notation: 'compact', maximumFractionDigits: 1 });

    Chart.defaults.font.family = "'Work Sans', system-ui, sans-serif";
    Chart.defaults.color = TEXTO;
    Chart.defaults.plugins.legend.display = false;   // cada gráfico tiene una sola serie
    Chart.defaults.plugins.tooltip.backgroundColor = TEXTO;
    Chart.defaults.plugins.tooltip.padding = 10;
    Chart.defaults.plugins.tooltip.displayColors = false;
    Chart.defaults.maintainAspectRatio = false;

    const ejeMontos = {
        beginAtZero: true,
        grid: { color: REJILLA },
        border: { display: false },
        ticks: { callback: (valor) => '₡' + compacto.format(valor) }
    };
    const ejeSinRejilla = { grid: { display: false }, border: { color: REJILLA } };

    // Ventas por día: una barra por día; los días sin ventas quedan en cero.
    new Chart(document.getElementById('graficoDias'), {
        type: 'bar',
        data: {
            labels: datosReporte.dias.etiquetas,
            datasets: [{
                label: 'Ventas',
                data: datosReporte.dias.montos.map(Number),
                backgroundColor: COLOR,
                hoverBackgroundColor: '#8a4632',
                borderRadius: 4,
                borderSkipped: 'start',
                maxBarThickness: 24
            }]
        },
        options: {
            interaction: { mode: 'index', intersect: false },
            scales: {
                x: { ...ejeSinRejilla, ticks: { autoSkip: true, maxTicksLimit: 12, maxRotation: 0 } },
                y: ejeMontos
            },
            plugins: { tooltip: { callbacks: { label: (c) => 'Vendido: ' + colones.format(c.parsed.y) } } }
        }
    });

    // Ventas por categoría: barras horizontales para comparar montos.
    new Chart(document.getElementById('graficoCategorias'), {
        type: 'bar',
        data: {
            labels: datosReporte.categorias.etiquetas,
            datasets: [{
                data: datosReporte.categorias.montos.map(Number),
                backgroundColor: COLOR,
                borderRadius: 4,
                borderSkipped: 'start',
                maxBarThickness: 28
            }]
        },
        options: {
            indexAxis: 'y',
            scales: { x: ejeMontos, y: ejeSinRejilla },
            plugins: { tooltip: { callbacks: { label: (c) => colones.format(c.parsed.x) } } }
        }
    });

    // Pedidos por estado: cantidad de pedidos, incluidos pendientes y cancelados.
    new Chart(document.getElementById('graficoEstados'), {
        type: 'bar',
        data: {
            // Etiquetas largas en dos líneas para que no se monten en pantallas pequeñas.
            labels: datosReporte.estados.etiquetas.map((e) => e.includes(' de ') ? e.split(' de ').map((t, i) => i ? 'de ' + t : t) : e),
            datasets: [{
                data: datosReporte.estados.conteo,
                backgroundColor: COLOR,
                borderRadius: 4,
                borderSkipped: 'start',
                maxBarThickness: 40
            }]
        },
        options: {
            scales: {
                x: { ...ejeSinRejilla, ticks: { maxRotation: 0, autoSkip: false, font: { size: 11 } } },
                y: { beginAtZero: true, grid: { color: REJILLA }, border: { display: false }, ticks: { precision: 0 } }
            },
            plugins: {
                tooltip: { callbacks: { label: (c) => c.parsed.y + (c.parsed.y === 1 ? ' pedido' : ' pedidos') } }
            }
        }
    });
})();
