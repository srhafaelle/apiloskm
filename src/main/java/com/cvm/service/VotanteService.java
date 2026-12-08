package com.cvm.service;


import com.cvm.model.Votante;

import java.util.List;
import java.util.Optional;

public interface VotanteService {

    // Consulta
    Optional<Votante> buscarPorCedula(Integer cedula);

    // Registro
    Votante registrarVotante(Votante votante);

    // Modificación
    Votante actualizarVotante(String id, Votante votanteDetalles);

    List<Votante>findByVoto(Boolean votos);
}