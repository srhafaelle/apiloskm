package com.cvm.service;

import com.cvm.dto.ArrimeSyncRequest;
import com.cvm.model.Arrime;
import com.cvm.model.CuotaArrime;
import com.cvm.model.EstadoCuota;
import com.cvm.model.TipoDeArrime;
import com.cvm.repository.ArrimeRepository;
import com.cvm.repository.BrigadaMineraRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class ArrimeServiceImpl implements ArrimeService {

    private final ArrimeRepository arrimeRepository;
    private final BrigadaMineraRepository brigadaRepository;

    @Override
    @Transactional
    public void procesarArrime(ArrimeSyncRequest request, String contralorEmail) {

        LocalDateTime fechaOperacion = request.getFechaCobroLocal() != null ?
                request.getFechaCobroLocal() : LocalDateTime.now();

        // 1. Generamos el Número de Ticket Oficial del backend
        String numeroTicketOficial = generarNumeroTicket(fechaOperacion);

        // 2. LÓGICA DE NEGOCIO: Cálculo estricto del monto
        Double montoFinalOro = request.getMontoOro();
        Double pesoBrutoFinal = request.getPesoBruto() != null ? request.getPesoBruto() : request.getProduccion();
        Double leyFinal = request.getLey();

        if (leyFinal != null && leyFinal > 0 && pesoBrutoFinal != null && pesoBrutoFinal > 0) {
            // Ejemplo: Barra de 100g con ley 905.2 -> 100 * (905.2 / 1000) = 90.52g de Oro Fino
            montoFinalOro = pesoBrutoFinal * (leyFinal / 1000.0);
        }
        // Escenario B: Es Material Bruto de DRAGA (Se cobra el 5% estándar)
        else if (request.getTipoDeArrime() == TipoDeArrime.DRAGA) {
            if (pesoBrutoFinal == null || pesoBrutoFinal <= 0) {
                throw new IllegalArgumentException("Para el cobro de DRAGA, el peso bruto (producción) es obligatorio y mayor a 0.");
            }
            montoFinalOro = pesoBrutoFinal * 0.05;
        }

        // 3. Construimos el registro
        Arrime nuevoArrime = Arrime.builder()
                .mineroId(request.getMineroId())
                .mineroNombre(request.getMineroNombre())
                .mineroCedula(request.getMineroCedula())
                .numeroSeguimiento(request.getNumeroSeguimiento()) // El de Flutter
                .numeroTicket(numeroTicketOficial) // El Oficial
                .sectorMineroId(request.getSectorMineroId())
                .tipoDeArrime(request.getTipoDeArrime())
                .produccion(request.getProduccion())
                .pesoBruto(pesoBrutoFinal) // Guardamos el peso bruto
                .ley(leyFinal)             // Guardamos la ley
                .montoOro(montoFinalOro)   // Peso Fino
                .contralor(contralorEmail)
                .fechaCobroLocal(fechaOperacion)
                .build();

        // ---------------------------------------------------------
        // NUEVA LÓGICA: ABONO A LA DEUDA DE LA BRIGADA
        // ---------------------------------------------------------
        if (request.getBrigadaId() != null && !request.getBrigadaId().isEmpty()) {
            brigadaRepository.findById(request.getBrigadaId()).ifPresent(brigada -> {
                double montoAPagar = nuevoArrime.getMontoOro();

                // Recorremos las cuotas pendientes de más antigua a más nueva
                for (CuotaArrime cuota : brigada.getHistorialCuotas()) {
                    if (montoAPagar <= 0) break;
                    if (cuota.getEstado() == EstadoCuota.PAGADA) continue;

                    double deudaCuota = cuota.getSaldoPendiente();
                    if (montoAPagar >= deudaCuota) {
                        // Paga la cuota completa
                        cuota.setMontoPagadoOro(cuota.getMontoExigidoOro());
                        cuota.setEstado(EstadoCuota.PAGADA);
                        cuota.setFechaPagoCompletado(LocalDateTime.now());
                        montoAPagar -= deudaCuota;
                    } else {
                        // Paga un abono parcial
                        cuota.setMontoPagadoOro(cuota.getMontoPagadoOro() + montoAPagar);
                        cuota.setEstado(EstadoCuota.PARCIAL);
                        montoAPagar = 0; // Se acabó el oro
                    }
                }
                // Guardamos el ticket en el historial de la brigada y guardamos la brigada
                brigada.getHistorialArrimes().add(nuevoArrime);
                brigadaRepository.save(brigada);
            });
        }


        arrimeRepository.save(nuevoArrime);
    }

    @Transactional
    public void procesarArrimesEnLote(List<ArrimeSyncRequest> requests, String contralorEmail) {
        log.info("Iniciando sincronización de {} arrimes offline", requests.size());
        for (ArrimeSyncRequest req : requests) {
            try {
                // IMPORTANTE: Validamos por número de seguimiento, porque el ticket aún no existe
                if (req.getNumeroSeguimiento() != null && arrimeRepository.existsByNumeroSeguimiento(req.getNumeroSeguimiento())) {
                    log.warn("El arrime offline {} ya fue sincronizado. Saltando...", req.getNumeroSeguimiento());
                    continue;
                }
                procesarArrime(req, contralorEmail);
            } catch (Exception e) {
                log.error("Error al sincronizar arrime {}: {}", req.getNumeroSeguimiento(), e.getMessage());
            }
        }
    }

    public List<Arrime> allArrime() {
        return arrimeRepository.findAll();
    }

    public boolean existsByNumeroTicket(String numeroDeTicket) {
        return arrimeRepository.existsByNumeroTicket(numeroDeTicket);
    }

    @Override
    public Arrime findByNumeroTicket(String ticket) {
        return arrimeRepository.findByNumeroTicket(ticket);
    }

    public String generarNumeroTicket(LocalDateTime fechaCobro) {
        int mes = fechaCobro.getMonthValue();
        int anio = fechaCobro.getYear();

        LocalDateTime inicioMes = YearMonth.of(anio, mes).atDay(1).atStartOfDay();
        LocalDateTime finMes = YearMonth.of(anio, mes).atEndOfMonth().atTime(23, 59, 59, 999999999);

        Optional<Arrime> ultimoArrime = arrimeRepository
                .findTopByFechaCobroLocalBetweenOrderByFechaCobroLocalDesc(inicioMes, finMes);

        int correlativo = 1;

        if (ultimoArrime.isPresent() && ultimoArrime.get().getNumeroTicket() != null) {
            String ticketAnterior = ultimoArrime.get().getNumeroTicket();
            try {
                String[] partes = ticketAnterior.split("AE-");
                if (partes.length > 1) {
                    String[] subPartes = partes[1].split("-");
                    correlativo = Integer.parseInt(subPartes[0]) + 1;
                }
            } catch (Exception e) {
                log.warn("Error parseando el ticket anterior: {}", e.getMessage());
            }
        }

        return String.format("N. CVM-GGP-GPM-LOS KILOMETROS AE-%02d-%02d-%d", correlativo, mes, anio);
    }

    public List<Arrime> findByMineroId(String mineroId) {
        return arrimeRepository.findByMineroId(mineroId);
    }

    public List<Arrime> obtenerReporteArrimes(String fechaInicioStr, String fechaFinStr) {
        if (fechaInicioStr == null || fechaFinStr == null || fechaInicioStr.isEmpty() || fechaFinStr.isEmpty()) {
            return arrimeRepository.findAll(); // Si no hay fechas, devuelve todo
        }

        try {
            // Limpiamos la 'Z' al final si Flutter la envía, para evitar errores de parseo
            String inicioLimpio = fechaInicioStr.replace("Z", "");
            String finLimpio = fechaFinStr.replace("Z", "");

            LocalDateTime inicio = LocalDateTime.parse(inicioLimpio);
            LocalDateTime fin = LocalDateTime.parse(finLimpio);

            return arrimeRepository.findByFechaCobroLocalBetweenOrderByFechaCobroLocalDesc(inicio, fin);
        } catch (Exception e) {
            log.error("Error parseando fechas en reporte de arrimes: {}", e.getMessage());
            // Fallback: si falla el parseo, devolvemos todo para no romper la app
            return arrimeRepository.findAll();
        }
    }
}