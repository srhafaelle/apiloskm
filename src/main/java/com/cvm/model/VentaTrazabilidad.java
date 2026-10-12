// src/main/java/com/cvm/model/VentaTrazabilidad.java
package com.cvm.model;

import lombok.*;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "ventas_trazabilidad")
public class VentaTrazabilidad {

    @Id
    private String id;

    // De dónde sale
    private String ingresoStockId; // El ID del registro de la Gandola (Factura)
    private String numeroDeFactura; // Guardamos la factura directo para consultas más rápidas

    // A dónde va
    private String ventaId; // El ID de la venta en el POS
    private String mineroId;
    private String beneficiarioNombre;

    // Cuánto se asignó
    private Double cantidadAsignada;

    private LocalDateTime fechaAsignacion;
}