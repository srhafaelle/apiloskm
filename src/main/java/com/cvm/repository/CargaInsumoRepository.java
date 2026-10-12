package com.cvm.repository;
import com.cvm.model.CargaInsumo;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface CargaInsumoRepository extends MongoRepository<CargaInsumo, String> {

    //comentario dde cambio
    List<CargaInsumo> findByProductoIdOrderByFechaDeRecepcionDesc(String productoId);

    List<CargaInsumo> findByPuntoDistribucionIdAndFechaDeRecepcionBetween(String puntoDistribucionId, LocalDateTime start, LocalDateTime end);

    // Fíjate que ahora dice "PuntoDistribucionId" en lugar de "CentroId"
    List<CargaInsumo> findByProductoIdAndPuntoDistribucionIdAndLitrosDisponiblesGreaterThanOrderByFechaDeRecepcionAsc(
            String productoId, String puntoDistribucionId, Double litrosDisponiblesMin);
}