package com.cvm.service;

import com.cvm.model.Votante;
import com.cvm.repository.VotanteRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class VotanteServiceImpl implements VotanteService {

    @Autowired
    private VotanteRepository votanteRepository;

    @Override
    public Optional<Votante> buscarPorCedula(Integer cedula) {
        return votanteRepository.findByCedula(cedula);
    }

    @Override
    public Votante registrarVotante(Votante votante) {
        // Validar si la cédula ya existe para evitar duplicados
        Optional<Votante> existente = votanteRepository.findByCedula(votante.getCedula());
        if (existente.isPresent()) {
            throw new RuntimeException("Ya existe un votante registrado con la cédula: " + votante.getCedula());
        }
        return votanteRepository.save(votante);
    }

    @Override
    public Votante actualizarVotante(String id, Votante votanteDetalles) {
        Votante votanteExistente = votanteRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Votante no encontrado con el ID: " + id));

        // Actualizar los campos
        votanteExistente.setEsCvm(votanteDetalles.getEsCvm());
        votanteExistente.setSector(votanteDetalles.getSector());
        votanteExistente.setNombreApellido(votanteDetalles.getNombreApellido());
        votanteExistente.setCedula(votanteDetalles.getCedula());
        votanteExistente.setTelefono(votanteDetalles.getTelefono());
        votanteExistente.setVoto(votanteDetalles.getVoto());
        votanteExistente.setDireccion(votanteDetalles.getDireccion());
        votanteExistente.setCentroVotacion(votanteDetalles.getCentroVotacion());

        return votanteRepository.save(votanteExistente);
    }

    @Override
    public List<Votante> findByVoto(Boolean votos) {


        return votanteRepository.findByVoto(votos);
    }

}