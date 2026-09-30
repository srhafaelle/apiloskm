package com.cvm.model;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field; // IMPORTANTE
import java.time.LocalDateTime;


@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Document(collection = "cargas_insumos")
public class CargaInsumo {

    @Id
    private String id;

    private String productoId;
    private String nombreProducto;
    private String puntoDistribucionId;
    private String nombreCentro;
    private String usuarioReceptor;

    // --- ENLAZAMOS LOS NOMBRES DEL CÓDIGO CON LOS DE MONGODB ---

    @Field("numeroFactura")
    private String numeroDeFactura;

    private String numeroDeControl;
    private String chofer;
    private String idChofer;

    @Field("fechaRecepcion")
    private LocalDateTime fechaDeRecepcion;

    private LocalDateTime fechaDeFacturacion;
    private Double litrajeDeFactura;

    @Field("cantidadLitros") // <-- AQUÍ ESTABA EL ERROR SILENCIOSO
    private Double litrajeRecibido;

    private String observacion;
}