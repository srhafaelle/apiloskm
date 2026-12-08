package com.cvm.service;

import com.cvm.dto.EmpleadoBrigadaRequest;
import com.cvm.model.BrigadaMinera;
import com.cvm.model.EmpleadoBrigada;
import com.cvm.repository.BrigadaMineraRepository;
import com.cvm.repository.EmpleadoBrigadaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class EmpleadoBrigadaServiceImpl implements EmpleadoBrigadaService{
    private final EmpleadoBrigadaRepository empleadoRepository;
    private final BrigadaMineraRepository brigadaRepository;

    @Override
    public EmpleadoBrigada registrarEmpleado(String brigadaId, EmpleadoBrigadaRequest request) {
        // 1. Buscamos la brigada destino
        BrigadaMinera brigada = brigadaRepository.findById(brigadaId)
                .orElseThrow(() -> new RuntimeException("Brigada no encontrada"));

        // 2. Verificamos exclusividad por cédula
        Optional<EmpleadoBrigada> empleadoExistente = empleadoRepository.findByCedula(request.getCedula());

        if (empleadoExistente.isPresent()) {
            EmpleadoBrigada empleado = empleadoExistente.get();
            // Si ya pertenece a esta misma brigada
            if (brigadaId.equals(empleado.getBrigadaActualId())) {
                throw new RuntimeException("El empleado ya pertenece a esta brigada.");
            } else {
                // Si pertenece a OTRA brigada
                throw new RuntimeException("El empleado ya está registrado en la brigada: " + empleado.getBrigadaActualNombre() + ". Debe ser retirado de allí primero.");
            }
        }

        // 3. Si está libre, lo creamos
        EmpleadoBrigada nuevoEmpleado = EmpleadoBrigada.builder()
                .cedula(request.getCedula())
                .nombres(request.getNombres())
                .apellidos(request.getApellidos())
                .cargo(request.getCargo())
                .brigadaActualId(brigada.getId())
                .brigadaActualNombre(brigada.getNombreBrigada())
                .activo(true)
                .build();

        return empleadoRepository.save(nuevoEmpleado);
    }

    @Override
    public List<EmpleadoBrigada> obtenerEmpleadosPorBrigada(String brigadaId) {
        return empleadoRepository.findByBrigadaActualId(brigadaId);
    }

    @Override
    public void retirarEmpleado(String empleadoId) {
        EmpleadoBrigada empleado = empleadoRepository.findById(empleadoId)
                .orElseThrow(() -> new RuntimeException("Empleado no encontrado"));

        // Al retirarlo, lo dejamos "Libre"
        empleado.setBrigadaActualId(null);
        empleado.setBrigadaActualNombre(null);
        empleadoRepository.save(empleado);
    }
}
