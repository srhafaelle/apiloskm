package com.cvm.service;

import com.cvm.dto.AsignacionMiembroRequest;
import com.cvm.dto.BrigadaRequest;
import com.cvm.dto.PlanArrimeRequest;
import com.cvm.model.BrigadaMinera;
import com.cvm.model.Minero;
import com.cvm.model.PlanArrime;
import com.cvm.repository.BrigadaMineraRepository;
import com.cvm.repository.MineroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class BrigadaServiceImpl {

    private final BrigadaMineraRepository brigadaRepository;
    private final MineroRepository mineroRepository;
    private final EmpleadoBrigadaService empleadoBrigadaService;
    private final MineroServiceImpl mineroService;
    @Transactional
    public BrigadaMinera crearBrigada(BrigadaRequest request) {
        log.info("Creando nueva Brigada: {}", request.getNombreBrigada());

        BrigadaMinera nuevaBrigada = BrigadaMinera.builder()
                .nombreBrigada(request.getNombreBrigada())
                .municipio(request.getMunicipio())
                .parroquia(request.getParroquia())
                .areaExtraccion(request.getAreaExtraccion())
                .vocerosPrincipales(request.getVocerosPrincipales() != null ? request.getVocerosPrincipales() : new HashMap<>())
                .vocerosAuxiliares(request.getVocerosAuxiliares() != null ? request.getVocerosAuxiliares() : new HashMap<>())
                .integrantesIds(request.getIntegrantesIds() != null ? request.getIntegrantesIds() : new HashSet<>())
                .equipos(request.getEquipos())
                .build();

        // Genera el código único (BRG-XXXX-XXXX)
        nuevaBrigada.generarNumeroUnico();

        BrigadaMinera brigadaGuardada = brigadaRepository.save(nuevaBrigada);

        // Actualizamos a todos los mineros involucrados para que sepan que pertenecen a esta brigada
        vincularMinerosABrigada(brigadaGuardada);

        return brigadaGuardada;
    }

    public List<BrigadaMinera> obtenerTodasLasBrigadas() {
        return brigadaRepository.findAll();
    }

    public BrigadaMinera obtenerBrigadaPorId(String id) {
        return brigadaRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Brigada no encontrada con ID: " + id));
    }

    @Transactional
    public BrigadaMinera actualizarBrigada(String id, BrigadaRequest request) {
        BrigadaMinera brigada = obtenerBrigadaPorId(id);

        brigada.setNombreBrigada(request.getNombreBrigada());
        brigada.setMunicipio(request.getMunicipio());
        brigada.setParroquia(request.getParroquia());
        brigada.setAreaExtraccion(request.getAreaExtraccion());
        brigada.setVocerosPrincipales(request.getVocerosPrincipales());
        brigada.setVocerosAuxiliares(request.getVocerosAuxiliares());
        brigada.setIntegrantesIds(request.getIntegrantesIds());

        if (request.getEquipos() != null) {
            brigada.setEquipos(request.getEquipos());
        }

        BrigadaMinera brigadaActualizada = brigadaRepository.save(brigada);
        vincularMinerosABrigada(brigadaActualizada);

        return brigadaActualizada;
    }

    // --- FUNCIÓN INTERNA DE SINCRONIZACIÓN ---
    // Recorre todos los IDs de la brigada y le inyecta el "brigadaActualId" al perfil del Minero
    private void vincularMinerosABrigada(BrigadaMinera brigada) {
        Set<String> todosLosIds = new HashSet<>(brigada.getIntegrantesIds());
        todosLosIds.addAll(brigada.getVocerosPrincipales().values());
        todosLosIds.addAll(brigada.getVocerosAuxiliares().values());

        for (String mineroId : todosLosIds) {
            if (mineroId != null && !mineroId.isEmpty()) {
                mineroRepository.findById(mineroId).ifPresent(minero -> {
                    minero.setBrigadaActualId(brigada.getId());
                    mineroRepository.save(minero);
                });
            }
        }
    }

    @Transactional
    public BrigadaMinera asignarMiembroABrigada(String brigadaId, AsignacionMiembroRequest request) {
        String mineroId = request.getMineroId();
        String rol = request.getRolEnBrigada();

        Minero minero = mineroRepository.findById(mineroId)
                .orElseThrow(() -> new RuntimeException("Minero no encontrado"));

        // 1. REGLA DE EXCLUSIVIDAD: Si ya estaba en otra brigada, lo sacamos de allá
        if (minero.getBrigadaActualId() != null && !minero.getBrigadaActualId().equals(brigadaId)) {
            brigadaRepository.findById(minero.getBrigadaActualId()).ifPresent(brigadaAnterior -> {
                brigadaAnterior.getIntegrantesIds().remove(mineroId);
                brigadaAnterior.getVocerosPrincipales().values().removeIf(val -> val.equals(mineroId));
                brigadaAnterior.getVocerosAuxiliares().values().removeIf(val -> val.equals(mineroId));
                brigadaRepository.save(brigadaAnterior);
                log.info("Minero {} removido de su brigada anterior {}", minero.getCedula(), brigadaAnterior.getNombreBrigada());
            });
        }

        // 2. Traemos la nueva brigada
        BrigadaMinera nuevaBrigada = obtenerBrigadaPorId(brigadaId);

        // 3. Limpiamos cualquier rol previo que tuviera dentro de ESTA misma brigada (por si lo están ascendiendo/degradando)
        nuevaBrigada.getIntegrantesIds().remove(mineroId);
        nuevaBrigada.getVocerosPrincipales().values().removeIf(val -> val.equals(mineroId));
        nuevaBrigada.getVocerosAuxiliares().values().removeIf(val -> val.equals(mineroId));

        // 4. Lo asignamos al nuevo rol
        if (rol.equals("BASE")) {
            nuevaBrigada.getIntegrantesIds().add(mineroId);
        } else if (rol.startsWith("VOCERO_PRINCIPAL_")) {
            String cargo = rol.replace("VOCERO_PRINCIPAL_", ""); // Ej: ORGANIZACION
            nuevaBrigada.getVocerosPrincipales().put(cargo, mineroId);
        } else if (rol.startsWith("VOCERO_AUXILIAR_")) {
            String cargo = rol.replace("VOCERO_AUXILIAR_", "");
            nuevaBrigada.getVocerosAuxiliares().put(cargo, mineroId);
        }

        BrigadaMinera brigadaActualizada = brigadaRepository.save(nuevaBrigada);

        // 5. Actualizamos el perfil del minero
        minero.setBrigadaActualId(brigadaId);
        mineroRepository.save(minero);

        return brigadaActualizada;
    }

    @Transactional
    public BrigadaMinera actualizarPlanArrime(String brigadaId, PlanArrimeRequest request) {
        log.info("Actualizando Plan de Arrime para Brigada ID: {}", brigadaId);

        BrigadaMinera brigada = obtenerBrigadaPorId(brigadaId);

        // 1. Si no tiene plan, lo creamos
        if (brigada.getPlanArrime() == null) {
            PlanArrime nuevoPlan = PlanArrime.builder()
                    .activo(true)
                    .cuotaMensualAsignada(request.getCuotaMensualAsignada())
                    .fechaInicioPlan(java.time.LocalDate.now())
                    .build();
            brigada.setPlanArrime(nuevoPlan);
        } else {
            // 2. Si ya tiene plan, lo actualizamos (Flexibilidad Operativa)
            brigada.getPlanArrime().setActivo(true);
            brigada.getPlanArrime().setCuotaMensualAsignada(request.getCuotaMensualAsignada());

            // Opcional: Podrías guardar el 'motivoAjuste' en algún log de auditoría aquí si lo deseas.
        }

        return brigadaRepository.save(brigada);
    }

    @Transactional
    public BrigadaMinera paralizarPlanArrime(String brigadaId) {
        log.warn("Paralizando Plan de Arrime para Brigada ID: {}", brigadaId);
        BrigadaMinera brigada = obtenerBrigadaPorId(brigadaId);

        if (brigada.getPlanArrime() != null) {
            brigada.getPlanArrime().setActivo(false);
            // Al paralizar, la cuota se vuelve 0 para no generar deuda futura
            brigada.getPlanArrime().setCuotaMensualAsignada(0.0);
            brigadaRepository.save(brigada);
        }

        return brigada;
    }

    public com.cvm.dto.OrganigramaResponseDTO obtenerOrganigramaCompleto(String brigadaId) {
        BrigadaMinera brigada = obtenerBrigadaPorId(brigadaId);

        // 1. Cruzar IDs de Voceros Principales
        java.util.Map<String, com.cvm.dto.MineroDTO> vocerosPrincipalesFull = new java.util.HashMap<>();
        if (brigada.getVocerosPrincipales() != null) {
            brigada.getVocerosPrincipales().forEach((cargo, mineroId) -> {
                if (mineroId != null && !mineroId.isEmpty()) {
                    try {
                        vocerosPrincipalesFull.put(cargo, mineroService.obtenerPerfilMinero(mineroId));
                    } catch (Exception e) {
                        log.warn("No se pudo cargar el perfil del vocero principal ID: {}", mineroId);
                    }
                }
            });
        }

        // 2. Cruzar IDs de Voceros Auxiliares
        java.util.Map<String, com.cvm.dto.MineroDTO> vocerosAuxiliaresFull = new java.util.HashMap<>();
        if (brigada.getVocerosAuxiliares() != null) {
            brigada.getVocerosAuxiliares().forEach((cargo, mineroId) -> {
                if (mineroId != null && !mineroId.isEmpty()) {
                    try {
                        vocerosAuxiliaresFull.put(cargo, mineroService.obtenerPerfilMinero(mineroId));
                    } catch (Exception e) {
                        log.warn("No se pudo cargar el perfil del vocero auxiliar ID: {}", mineroId);
                    }
                }
            });
        }

        // 3. Obtener los Empleados Base (Desde la colección EmpleadoBrigada)
        List<com.cvm.model.EmpleadoBrigada> empleados = empleadoBrigadaService.obtenerEmpleadosPorBrigada(brigadaId);

        return com.cvm.dto.OrganigramaResponseDTO.builder()
                .vocerosPrincipales(vocerosPrincipalesFull)
                .vocerosAuxiliares(vocerosAuxiliaresFull)
                .empleadosBase(empleados)
                .build();
    }
}