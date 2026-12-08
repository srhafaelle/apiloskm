package com.cvm.model;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.time.LocalDateTime;
import java.util.*;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "brigadas")
public class BrigadaMinera {

    @Id
    private String id;

    private String nombreBrigada;

    // Datos de ubicación
    private String municipio;
    private String parroquia;
    private String areaExtraccion;

    @Indexed(unique = true)
    private String numeroUnicoRegistro;

    @Builder.Default
    private LocalDateTime fechaRegistro = LocalDateTime.now();

    // ===== ESTRUCTURA DE VOCERÍAS (ACTA) =====
    @Builder.Default
    private Map<String, String> vocerosPrincipales = new HashMap<>();

    @Builder.Default
    private Map<String, String> vocerosAuxiliares = new HashMap<>();

    // ===== LISTA GENERAL DE INTEGRANTES =====
    @Builder.Default
    private Set<String> integrantesIds = new HashSet<>();

    // ===== CAPACIDAD OPERATIVA =====
    @Builder.Default
    private List<Equipo> equipos = new ArrayList<>();

    private String codigoDebrigada;

    // ==========================================
    // NUEVO: PLAN DE ARRIME MENSUAL (REGLA DE NEGOCIO)
    // ==========================================
    private PlanArrime planArrime;

    // ==========================================
    // CONTROL DE DEUDA Y AUDITORÍA DE TICKETS
    // ==========================================
    @Builder.Default
    private List<CuotaArrime> historialCuotas = new ArrayList<>();

    @Builder.Default
    private List<Arrime> historialArrimes = new ArrayList<>();

    // ==========================================
    // MÉTODOS DE UTILIDAD
    // ==========================================
    public void generarNumeroUnico() {
        if (this.numeroUnicoRegistro == null) {
            String uuidPart = UUID.randomUUID().toString().substring(0, 8).toUpperCase();
            this.numeroUnicoRegistro = "BRG-" + uuidPart.substring(0,4) + "-" + uuidPart.substring(4);
        }
    }

    public Double obtenerDeudaTotalArrime() {
        if (historialCuotas == null) return 0.0;
        return historialCuotas.stream()
                .filter(c -> c.getEstado() != EstadoCuota.PAGADA)
                .mapToDouble(CuotaArrime::getSaldoPendiente)
                .sum();
    }

    @JsonIgnore
    public Set<String> getTodosLosMinerosIds() {
        Set<String> todos = new HashSet<>(integrantesIds);
        if (vocerosPrincipales != null) todos.addAll(vocerosPrincipales.values());
        if (vocerosAuxiliares != null) todos.addAll(vocerosAuxiliares.values());
        return todos;
    }
}