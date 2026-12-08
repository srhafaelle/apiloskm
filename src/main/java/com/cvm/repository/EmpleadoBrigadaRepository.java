package com.cvm.repository;
import com.cvm.model.EmpleadoBrigada;
import org.springframework.data.mongodb.repository.MongoRepository;
import java.util.List;
import java.util.Optional;

public interface EmpleadoBrigadaRepository extends MongoRepository<EmpleadoBrigada, String> {
    Optional<EmpleadoBrigada> findByCedula(String cedula);
    List<EmpleadoBrigada> findByBrigadaActualId(String brigadaId);
    boolean existsByCedula(String cedula);
}