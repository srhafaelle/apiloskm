package com.cvm.model;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "empleados_brigadas")
public class EmpleadoBrigada {

    @Id
    private String id;

    @Indexed(unique = true) // Garantiza que una cédula de empleado exista solo 1 vez
    private String cedula;

    private String nombres;
    private String apellidos;
    private String cargo; // Ej: "Maquinista", "Buzo", "Obrero"

    // --- REGLA DE EXCLUSIVIDAD ---
    private String brigadaActualId;
    private String brigadaActualNombre;

    @Builder.Default
    private boolean activo = true;

    @Builder.Default
    private LocalDateTime fechaRegistro = LocalDateTime.now();
}