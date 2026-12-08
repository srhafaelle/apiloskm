package com.cvm.dto;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class EmpleadoBrigadaRequest {
    @NotBlank(message = "La cédula es obligatoria")
    private String cedula;

    @NotBlank(message = "El nombre es obligatorio")
    private String nombres;

    @NotBlank(message = "El apellido es obligatorio")
    private String apellidos;

    @NotBlank(message = "El cargo es obligatorio")
    private String cargo;
}