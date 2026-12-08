package com.cvm.repository;

import com.cvm.model.Votante;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VotanteRepository extends MongoRepository<Votante, String> {

    Optional<Votante> findByCedula(Integer cedula);
    List<Votante> findByCentroVotacion(String centroVotacion);
    List<Votante> findByVoto(Boolean voto);
}