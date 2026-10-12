package com.cvm.repository;

import com.cvm.model.VentaTrazabilidad;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;

public interface VentaTrazabilidadRepository extends MongoRepository<VentaTrazabilidad, String> {
    List<VentaTrazabilidad> findByIngresoStockId(String ingresoStockId);
    List<VentaTrazabilidad> findByVentaId(String ventaId);
}