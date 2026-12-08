package com.cvm.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "votantes")
@AllArgsConstructor
@NoArgsConstructor
@Data
public class Votante {

    @Id
    private String id;

    private Boolean esCvm;
    private String sector;
    private String nombreApellido;
    private Integer cedula;
    private String telefono;
    private Boolean voto;
    private String direccion;
    private String centroVotacion;



}