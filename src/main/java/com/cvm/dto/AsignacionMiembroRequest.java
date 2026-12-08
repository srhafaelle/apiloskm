package com.cvm.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class AsignacionMiembroRequest {
    @NotBlank(message = "El ID del minero es obligatorio")
    private String mineroId;

    @NotBlank(message = "El rol en la brigada es obligatorio")
    private String rolEnBrigada;
    // Valores posibles: "BASE", "VOCERO_PRINCIPAL_ORGANIZACION", "VOCERO_AUXILIAR_MUJER", etc.
}