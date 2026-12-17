# boutique-tienda-web

Aplicación web para **Boutique**, una tienda de ropa femenina ficticia desarrollada como caso de estudio del curso. El proyecto modela una tienda en línea donde las clientas pueden explorar el catálogo, gestionar su carrito, realizar compras y dar seguimiento a sus pedidos, mientras el administrador administra productos e inventario, pedidos, cupones, consultas y reportes de ventas.

## Funcionalidades previstas

* **Cuentas:** registro, inicio y cierre de sesión, recuperación de contraseña y control de acceso según rol.
* **Catálogo:** filtros por categoría, talla y precio, ordenamiento, búsqueda, ofertas y guía de tallas.
* **Carrito y compra:** selección de talla y color, cupones de descuento, datos de envío y método de entrega.
* **Pagos:** tarjeta en modo de prueba y SINPE Móvil con verificación administrativa.
* **Pedidos:** confirmación, historial, seguimiento por estados y cancelación de pedidos pendientes.
* **Comunicación:** envío de consultas a la tienda (HU-24) y suscripción al boletín (HU-25).
* **Administración:** productos e inventario, pedidos, cupones y reportes de ventas con exportación CSV.
* **Calidad y pruebas:** pruebas automatizadas del sistema ejecutadas con Maven (HU-30).

## Forma de trabajo con ramas

* `main`: versión estable e integrada del proyecto. No se trabaja directamente aquí.
* `feature/...`: rama utilizada para desarrollar una historia de usuario o funcionalidad (por ejemplo, `feature/hu12-carrito` o `feature/contacto-testing`).
* `fix/...`: rama utilizada para corregir errores.

### Pasos para trabajar

1. Actualizar la rama `main` desde el remoto.
2. Crear una nueva rama desde `main` para la funcionalidad o tarea que se va a desarrollar.
3. Realizar los cambios y hacer commits con mensajes claros.
4. Subir la rama a GitHub.
5. Crear un Pull Request hacia `main`.
6. Solicitar la revisión de otro integrante del equipo.
7. Una vez revisado y aprobado, realizar el merge hacia `main` y limpiar la rama si corresponde.

Ejemplos de commits: `feat: agrega carrito de compras`, `fix: corrige total con cupón`, `docs: actualiza README`, `test: agrega pruebas automatizadas`.

## Requisitos y ejecución

Se necesita **Java 21**, **Maven** y **MySQL**.

1. Ejecutá `database/crear_base.sql` en MySQL una sola vez (crea la base de datos `boutique_db` con codificación `utf8mb4` / `utf8mb4_unicode_ci` y el usuario local `'boutique_user'@'localhost'` con privilegios sobre `boutique_db.*`).
2. Verificá que las credenciales de conexión en la configuración de Spring Boot (`application.properties` o `application.yml`) coincidan con tu entorno local y revisá que `data.sql` cargue los datos iniciales sin conflictos.
3. Desde la carpeta `boutique`, ejecutá:
   ```bash
   mvn spring-boot:run
