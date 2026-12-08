package com.cvm.dto;
import com.cvm.model.Equipo;
import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Data
public class BrigadaRequest {

    @NotBlank(message = "El nombre de la brigada es obligatorio")
    private String nombreBrigada;

    private String municipio;
    private String parroquia;
    private String areaExtraccion;

    // Mapas para estructurar el Acta Constitutiva: { "Cargo": "ID_Minero" }
    // Ej: { "Organización Territorial": "64a2b1c...", "Mujer Minera": "64a2b2d..." }
    private Map<String, String> vocerosPrincipales;
    private Map<String, String> vocerosAuxiliares;

    // Todos los miembros base (los que firman el acta)
    private Set<String> integrantesIds;

    // Capacidad operativa
    private List<Equipo> equipos;
}