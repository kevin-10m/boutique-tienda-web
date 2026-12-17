INSERT IGNORE INTO categoria (id_categoria, nombre, activo) VALUES
(1, 'Vestidos', true),
(2, 'Blusas', true),
(3, 'Accesorios', true);

INSERT IGNORE INTO producto
(id_producto, nombre, descripcion, precio, existencias, imagen, activo, id_categoria)
VALUES
(1, 'Vestido Lino Alba',
 'Vestido midi en lino natural, corte recto y estilo elegante.',
 42500, 12,
 'https://images.unsplash.com/photo-1595777457583-95e059d581b8?w=600',
 true, 1),

(2, 'Vestido Midi Rosé',
 'Vestido midi de estilo femenino en tonos suaves.',
 48000, 0,
 'https://images.unsplash.com/photo-1566174053879-31528523f8ae?w=600',
 true, 1),

(3, 'Vestido Noche Terra',
 'Vestido largo elegante para ocasiones especiales.',
 68000, 6,
 'https://images.unsplash.com/photo-1596783074918-c84cb06531ca?w=600',
 true, 1),

(4, 'Blusa Seda Marfil',
 'Blusa ligera de estilo clásico en tono marfil.',
 28000, 8,
 'https://images.unsplash.com/photo-1571044420976-94b71786bae8?auto=format&fit=crop&q=80&w=600',
 true, 2),

(5, 'Blusa Algodón Sol',
 'Blusa cómoda de algodón para uso diario.',
 22500, 15,
 'https://images.unsplash.com/photo-1605763240000-7e93b172d754?w=600',
 true, 2),

(6, 'Aretes Oro Luna',
 'Aretes delicados para complementar cualquier conjunto.',
 15900, 24,
 'https://images.unsplash.com/photo-1535632066927-ab7c9ab60908?w=600',
 true, 3),

(7, 'Bolso Cuero Nude',
 'Bolso en tono nude con diseño sencillo y elegante.',
 56000, 3,
 'https://images.unsplash.com/photo-1584917865442-de89df76afd3?w=600',
 true, 3);

UPDATE producto
SET imagen = 'https://images.unsplash.com/photo-1571044420976-94b71786bae8?auto=format&fit=crop&q=80&w=600'
WHERE id_producto = 4;

-- Distribución de ejemplo del inventario existente por talla y color.
INSERT IGNORE INTO variante (id_producto, talla, color, existencias) VALUES
(1, 'S', 'Natural', 4), (1, 'M', 'Natural', 6), (1, 'L', 'Natural', 2),
(1, 'M', 'Negro', 0), (2, 'M', 'Rosado', 0),
(3, 'S', 'Terracota', 2), (3, 'M', 'Terracota', 4),
(4, 'S', 'Marfil', 2), (4, 'M', 'Marfil', 4), (4, 'L', 'Marfil', 2),
(5, 'S', 'Amarillo', 5), (5, 'M', 'Amarillo', 5), (5, 'L', 'Blanco', 5),
(6, 'Única', 'Dorado', 24), (7, 'Única', 'Nude', 3);

-- Productos con descuento activo. El valor 0 del panel se respeta en cada reinicio.
UPDATE producto SET descuento = 15 WHERE id_producto = 3 AND descuento IS NULL;
UPDATE producto SET descuento = 20 WHERE id_producto = 5 AND descuento IS NULL;
UPDATE producto SET descuento = 10 WHERE id_producto = 6 AND descuento IS NULL;
UPDATE producto SET descuento = 0 WHERE descuento IS NULL;

-- Cuentas de prueba, con datos ficticios.
INSERT IGNORE INTO clienta (correo, clave_hash, rol, nombre) VALUES
('sofia.admin@boutique.test', '{bcrypt}$2a$10$UIXi8RG5RFPLbG06OjVWpOAzEd4PtW.frfh52RRRpNFmyaEPjGOcK', 'ADMIN', 'Sofía Admin'),
('ana.rodriguez@boutique.test', '{bcrypt}$2a$10$oE7jYeixPiMEnWy4yg7.g.1AXvQHBaXq4CKzFH13Li/4oVN0t.hMy', 'CLIENTA', 'Ana Rodríguez Vargas');

-- Cupones de prueba: uno vigente y otro vencido.
INSERT IGNORE INTO cupon (codigo, porcentaje, vencimiento, activo) VALUES
('VERANO10', 10, '2027-12-31', true),
('VENCIDO25', 25, '2025-01-31', true);

-- HU-29: pedidos históricos de ejemplo para que los reportes de ventas tengan datos.
-- Son pedidos ya cerrados (entregados, enviados o cancelados), por eso no modifican el inventario.
INSERT IGNORE INTO pedido
(id, numero, id_clienta, fecha, estado, entrega, nombre, telefono, provincia, canton, distrito, direccion,
 metodo_pago, comprobante, referencia_pago, cupon, subtotal, descuento, envio, total)
SELECT d.id, d.numero, c.id, DATE_SUB(NOW(), INTERVAL d.dias DAY), d.estado, d.entrega,
       'Ana Rodríguez Vargas', '88881234',
       IF(d.entrega = 'DOMICILIO', 'San José', NULL), IF(d.entrega = 'DOMICILIO', 'Escazú', NULL),
       IF(d.entrega = 'DOMICILIO', 'San Rafael', NULL), IF(d.entrega = 'DOMICILIO', 'Frente al parque central', NULL),
       d.metodo, IF(d.metodo = 'SINPE', '20261001', NULL), IF(d.metodo = 'TARJETA', CONCAT('SIM-', d.id), NULL),
       d.cupon, d.subtotal, d.descuento, d.envio, d.subtotal - d.descuento + d.envio
FROM clienta c
JOIN (
    SELECT 1 id, 'BTQ-EJEMPLO-0001' numero, 26 dias, 'ENTREGADO' estado, 'DOMICILIO' entrega, 'TARJETA' metodo, NULL cupon, 85000 subtotal, 0 descuento, 3500 envio
    UNION ALL SELECT 2, 'BTQ-EJEMPLO-0002', 22, 'ENTREGADO', 'RETIRO', 'SINPE', NULL, 60310, 0, 0
    UNION ALL SELECT 3, 'BTQ-EJEMPLO-0003', 18, 'ENTREGADO', 'DOMICILIO', 'TARJETA', 'VERANO10', 57800, 5780, 3500
    UNION ALL SELECT 4, 'BTQ-EJEMPLO-0004', 15, 'CANCELADO', 'DOMICILIO', 'SINPE', NULL, 56000, 0, 3500
    UNION ALL SELECT 5, 'BTQ-EJEMPLO-0005', 11, 'ENTREGADO', 'DOMICILIO', 'TARJETA', NULL, 113600, 0, 3500
    UNION ALL SELECT 6, 'BTQ-EJEMPLO-0006', 8, 'ENTREGADO', 'RETIRO', 'TARJETA', NULL, 28000, 0, 0
    UNION ALL SELECT 7, 'BTQ-EJEMPLO-0007', 5, 'ENVIADO', 'DOMICILIO', 'SINPE', 'VERANO10', 72110, 7211, 3500
    UNION ALL SELECT 8, 'BTQ-EJEMPLO-0008', 2, 'ENVIADO', 'DOMICILIO', 'TARJETA', NULL, 42500, 0, 3500
) d
WHERE c.correo = 'ana.rodriguez@boutique.test';

INSERT IGNORE INTO detalle_pedido (id, id_pedido, id_variante, nombre_producto, talla, color, cantidad, precio_unitario)
SELECT d.id, d.id_pedido, v.id, p.nombre, v.talla, v.color, d.cantidad, d.precio
FROM (
    SELECT 1 id, 1 id_pedido, 1 producto, 'M' talla, 'Natural' color, 2 cantidad, 42500 precio
    UNION ALL SELECT 2, 2, 5, 'M', 'Amarillo', 1, 18000
    UNION ALL SELECT 3, 2, 4, 'S', 'Marfil', 1, 28000
    UNION ALL SELECT 4, 2, 6, 'Única', 'Dorado', 1, 14310
    UNION ALL SELECT 5, 3, 3, 'M', 'Terracota', 1, 57800
    UNION ALL SELECT 6, 4, 7, 'Única', 'Nude', 1, 56000
    UNION ALL SELECT 7, 5, 3, 'S', 'Terracota', 1, 57800
    UNION ALL SELECT 8, 5, 4, 'M', 'Marfil', 2, 28000
    UNION ALL SELECT 9, 6, 4, 'L', 'Marfil', 1, 28000
    UNION ALL SELECT 10, 7, 3, 'M', 'Terracota', 1, 57800
    UNION ALL SELECT 11, 7, 6, 'Única', 'Dorado', 1, 14310
    UNION ALL SELECT 12, 8, 1, 'S', 'Natural', 1, 42500
) d
JOIN variante v ON v.id_producto = d.producto AND v.talla = d.talla AND v.color = d.color
JOIN producto p ON p.id_producto = d.producto;
