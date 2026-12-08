package com.cvm.dto;
import com.cvm.model.TipoDeArrime;
import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ArrimeSyncRequest {
    private String mineroId;
    private String mineroNombre;
    private String mineroCedula;

    private String brigadaId;
    // El código único temporal que genera Flutter (ej. V123-AE-040826)
    private String numeroSeguimiento;

    private String sectorMineroId;
    private TipoDeArrime tipoDeArrime;

    private Double produccion;
    private Double pesoBruto;
    private Double ley;

    private Double montoOro;
    private LocalDateTime fechaCobroLocal;
}