package com.cvm.service;

import com.cvm.dto.EmpleadoBrigadaRequest;
import com.cvm.model.EmpleadoBrigada;

import java.util.List;

public interface EmpleadoBrigadaService {
    EmpleadoBrigada registrarEmpleado(String brigadaId, EmpleadoBrigadaRequest request);
    List<EmpleadoBrigada> obtenerEmpleadosPorBrigada(String brigadaId);
    void retirarEmpleado(String empleadoId);
}
