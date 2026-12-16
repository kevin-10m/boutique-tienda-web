package com.boutique.domain;

import jakarta.validation.constraints.*;

public record PerfilForm(
        @NotBlank @Size(max = 120) String nombre,
        @NotBlank @Pattern(regexp = "[+]?(?:[0-9][ -]?){7,14}[0-9]") @Size(max = 20) String telefono,
        @NotBlank String provincia,
        @NotBlank @Size(max = 60) String canton,
        @NotBlank @Size(max = 60) String distrito,
        @NotBlank @Size(max = 300) String direccion) {

    public static PerfilForm de(Clienta c) {
        return new PerfilForm(c.getNombre(), c.getTelefono(), c.getProvincia(),
                c.getCanton(), c.getDistrito(), c.getDireccion());
    }
}
