package com.cvm.controller;

import com.cvm.model.Votante;
import com.cvm.service.VotanteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequestMapping("/api/v1/votantes")
public class VotanteController {

    @Autowired
    private VotanteService votanteService;

    // CONSULTA: GET /api/v1/votantes/cedula/{cedula}
    @GetMapping("/cedula/{cedula}")
    public ResponseEntity<Votante> obtenerPorCedula(@PathVariable Integer cedula) {
        Optional<Votante> votante = votanteService.buscarPorCedula(cedula);
        return votante.map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND).build());
    }

    // REGISTRO: POST /api/v1/votantes
    @PostMapping
    public ResponseEntity<?> registrar(@RequestBody Votante votante) {
        try {
            Votante nuevoVotante = votanteService.registrarVotante(votante);
            return ResponseEntity.status(HttpStatus.CREATED).body(nuevoVotante);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(e.getMessage());
        }
    }

    // MODIFICACIÓN: PUT /api/v1/votantes/{id}
    @PutMapping("/{id}")
    public ResponseEntity<?> actualizar(@PathVariable String id, @RequestBody Votante votanteDetalles) {
        try {
            Votante votanteActualizado = votanteService.actualizarVotante(id, votanteDetalles);
            return ResponseEntity.ok(votanteActualizado);
        } catch (RuntimeException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(e.getMessage());
        }
    }

    // GET /api/v1/votantes/prospectos
    @GetMapping("/prospectos")
    public ResponseEntity<List<Votante>> obtenerProspectosLiderazgo() {
        // Asumiendo que agregaste buscarPorVoto(Boolean voto) en tu VotanteService
        return ResponseEntity.ok(votanteService.findByVoto(false));
    }
}