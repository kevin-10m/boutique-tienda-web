document.addEventListener('DOMContentLoaded', function () {
    document.querySelectorAll('[data-idioma]').forEach(function (enlace) {
        enlace.addEventListener('click', function (evento) {
            evento.preventDefault();
            var direccion = new URL(window.location.href);
            direccion.searchParams.set('lang', enlace.dataset.idioma);
            window.location.assign(direccion.toString());
        });
    });
});
