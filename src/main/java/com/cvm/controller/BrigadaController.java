package com.cvm.controller;
import com.cvm.dto.BrigadaRequest;
import com.cvm.dto.MineroDTO;
import com.cvm.model.BrigadaMinera;
import com.cvm.service.BrigadaServiceImpl;
import com.cvm.service.EmpleadoBrigadaServiceImpl;
import com.cvm.service.MineroService;
import com.cvm.service.MineroServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/brigadas")
@RequiredArgsConstructor
public class BrigadaController {

    private final BrigadaServiceImpl brigadaService;
    private final MineroServiceImpl mineroService;
    private final EmpleadoBrigadaServiceImpl empleadoBrigadaService;
    @GetMapping
    public ResponseEntity<List<BrigadaMinera>> listarBrigadas() {
        return ResponseEntity.ok(brigadaService.obtenerTodasLasBrigadas());
    }

    @GetMapping("/{id}")
    public ResponseEntity<BrigadaMinera> obtenerBrigada(@PathVariable String id) {
        return ResponseEntity.ok(brigadaService.obtenerBrigadaPorId(id));
    }

    @PostMapping
    public ResponseEntity<BrigadaMinera> registrarBrigada(@Valid @RequestBody BrigadaRequest request) {
        BrigadaMinera nuevaBrigada = brigadaService.crearBrigada(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(nuevaBrigada);
    }

    @PutMapping("/{id}")
    public ResponseEntity<BrigadaMinera> actualizarBrigada(
            @PathVariable String id,
            @Valid @RequestBody BrigadaRequest request) {

        BrigadaMinera brigadaActualizada = brigadaService.actualizarBrigada(id, request);
        return ResponseEntity.ok(brigadaActualizada);
    }

    @PostMapping("/{id}/miembros")
    public ResponseEntity<BrigadaMinera> asignarMiembro(
            @PathVariable String id,
            @Valid @RequestBody com.cvm.dto.AsignacionMiembroRequest request) {

        BrigadaMinera brigadaActualizada = brigadaService.asignarMiembroABrigada(id, request);
        return ResponseEntity.ok(brigadaActualizada);
    }

    // 1. Asignar o Editar el Plan de Arrime
    @PutMapping("/{id}/plan")
    public ResponseEntity<BrigadaMinera> actualizarPlanArrime(
            @PathVariable String id,
            @Valid @RequestBody com.cvm.dto.PlanArrimeRequest request) {

        BrigadaMinera brigadaActualizada = brigadaService.actualizarPlanArrime(id, request);
        return ResponseEntity.ok(brigadaActualizada);
    }

    // 2. Paralizar el Plan (Pausar la exigencia de oro)
    @PutMapping("/{id}/plan/paralizar")
    public ResponseEntity<BrigadaMinera> paralizarPlanArrime(@PathVariable String id) {
        BrigadaMinera brigadaActualizada = brigadaService.paralizarPlanArrime(id);
        return ResponseEntity.ok(brigadaActualizada);
    }

    @GetMapping("/buscar")
    public ResponseEntity<MineroDTO> buscarMineroPorCedula(@RequestParam String cedula) {
        try {
            MineroDTO perfil = mineroService.obtenerPerfilPorCedula(cedula);
            return ResponseEntity.ok(perfil);
        } catch (RuntimeException e) {
            // Si el servicio lanza excepción (no encontrado), devolvemos un 404 Not Found limpio
            return ResponseEntity.status(HttpStatus.NOT_FOUND).build();
        }
    }

    @PostMapping("/{id}/empleados")
    public ResponseEntity<?> registrarEmpleadoBase(
            @PathVariable String id,
            @Valid @RequestBody com.cvm.dto.EmpleadoBrigadaRequest request) {
        try {
            return ResponseEntity.ok(empleadoBrigadaService.registrarEmpleado(id, request));
        } catch (RuntimeException e) {
            return ResponseEntity.badRequest().body(java.util.Map.of("message", e.getMessage()));
        }
    }

    @GetMapping("/{id}/empleados")
    public ResponseEntity<List<com.cvm.model.EmpleadoBrigada>> obtenerEmpleadosBase(@PathVariable String id) {
        return ResponseEntity.ok(empleadoBrigadaService.obtenerEmpleadosPorBrigada(id));
    }

    @DeleteMapping("/empleados/{empleadoId}")
    public ResponseEntity<?> retirarEmpleadoBase(@PathVariable String empleadoId) {
        empleadoBrigadaService.retirarEmpleado(empleadoId);
        return ResponseEntity.ok().build();
    }

    @GetMapping("/{id}/organigrama")
    public ResponseEntity<com.cvm.dto.OrganigramaResponseDTO> obtenerOrganigrama(@PathVariable String id) {
        return ResponseEntity.ok(brigadaService.obtenerOrganigramaCompleto(id));
    }
}