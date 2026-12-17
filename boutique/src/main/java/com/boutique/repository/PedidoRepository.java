package com.boutique.repository;

import com.boutique.domain.EstadoPedido;
import com.boutique.domain.Pedido;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface PedidoRepository extends JpaRepository<Pedido, Long> {
    Optional<Pedido> findByNumeroAndClientaCorreo(String numero, String correo);

    List<Pedido> findByClientaCorreoOrderByFechaDesc(String correo);

    List<Pedido> findAllByOrderByFechaDesc();

    long countByEstado(EstadoPedido estado);

    /**
     * Cancela solo si el pedido sigue en uno de los estados permitidos y devuelve cuántas
     * filas cambió. Al ser una sola sentencia, si la clienta y el administrador cancelan a
     * la vez, solo una de las dos gana y el inventario se devuelve una sola vez.
     */
    @Modifying
    @Query("""
           update Pedido p set p.estado = com.boutique.domain.EstadoPedido.CANCELADO
           where p.id = :id and p.estado in :permitidos
           """)
    int marcarCancelado(@Param("id") Long id, @Param("permitidos") Collection<EstadoPedido> permitidos);

    /** Pedidos de un rango de fechas con sus productos, para armar los reportes de ventas. */
    @Query("""
           select distinct p from Pedido p
           left join fetch p.detalles d
           left join fetch d.variante v
           left join fetch v.producto pr
           left join fetch pr.categoria
           where p.fecha >= :desde and p.fecha < :hasta
           order by p.fecha asc
           """)
    List<Pedido> buscarParaReporte(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
