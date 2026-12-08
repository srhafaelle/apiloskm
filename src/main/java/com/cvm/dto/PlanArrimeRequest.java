package com.cvm.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class PlanArrimeRequest {

    @NotNull(message = "La cuota mensual es obligatoria")
    @Min(value = 0, message = "La cuota mensual no puede ser negativa") // Cambiado a 0 para permitir exoneración temporal
    private Double cuotaMensualAsignada;

    // Opcional: Un motivo de por qué se cambió (útil para auditoría gerencial)
    private String motivoAjuste;
}