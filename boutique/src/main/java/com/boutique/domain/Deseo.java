package com.boutique.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"id_clienta", "id_producto"}))
public class Deseo {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_clienta")
    private Clienta clienta;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_producto")
    private Producto producto;
}
