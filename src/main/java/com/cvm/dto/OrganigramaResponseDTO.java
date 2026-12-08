package com.cvm.dto;
import com.cvm.model.EmpleadoBrigada;
import lombok.Builder;
import lombok.Data;
import java.util.List;
import java.util.Map;

@Data
@Builder
public class OrganigramaResponseDTO {
    // Mapa: "ORGANIZACION" -> MineroDTO (con su nombre real y cédula)
    private Map<String, MineroDTO> vocerosPrincipales;
    private Map<String, MineroDTO> vocerosAuxiliares;

    // Lista de empleados base (La nueva colección)
    private List<EmpleadoBrigada> empleadosBase;
}