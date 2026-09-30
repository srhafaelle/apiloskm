package com.cvm.service;

import com.cvm.dto.IngresoStockRequest;
import com.cvm.dto.ProductoRequest;
import com.cvm.dto.ProductoStockResponse;
import com.cvm.model.CargaInsumo;
import com.cvm.model.Producto;
import com.cvm.model.Venta;
import com.cvm.repository.CargaInsumoRepository;
import com.cvm.repository.ProductoRepository;
import com.cvm.repository.VentaRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ProductoServiceImpl implements ProductoService {
    //comentario dde cambio
    private final ProductoRepository productoRepository;
    private final CargaInsumoRepository cargaInsumoRepository;
    private final VentaRepository ventaRepository;

    @Override
    public Producto createProducto(ProductoRequest request) {
        Producto producto = Producto.builder()
                .nombre(request.getNombre())
                .descripcion(request.getDescripcion())
                .unidad(request.getUnidad().toUpperCase())
                .precioOro(request.getPrecioOro())
                .activo(true)
                // Inicializamos todo en cero
                .stockFisico(0.0)
                .stockComprometido(0.0)
                .inventarioPorCentro(new ArrayList<>())
                .cantidadTotalDespachada(0.0)
                .oroRecaudadoHistorico(0.0)
                .build();

        return productoRepository.save(producto);
    }

    @Override
    public List<Producto> getAllProductos() {
        return productoRepository.findAll();
    }

    @Override
    public Producto updateProducto(String id, ProductoRequest request) {
        Producto producto = productoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

        producto.setNombre(request.getNombre());
        producto.setDescripcion(request.getDescripcion());
        producto.setPrecioOro(request.getPrecioOro());
        producto.setUnidad(request.getUnidad());

        return productoRepository.save(producto);
    }
    @Override
    @Transactional
    public Producto agregarStock(String productoId, IngresoStockRequest request, String usuarioReceptor) {
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

        Producto.StockCentro stockCentro = producto.getInventarioPorCentro().stream()
                .filter(c -> c.getPuntoDistribucionId().equals(request.getCentroId()))
                .findFirst()
                .orElse(null);

        // Agregamos al tanque físico del centro (usando litrajeRecibido)
        if (stockCentro != null) {
            stockCentro.setCantidad(stockCentro.getCantidad() + request.getLitrajeRecibido());
        } else {
            producto.getInventarioPorCentro().add(new Producto.StockCentro(
                    request.getCentroId(), request.getNombreCentro(), request.getLitrajeRecibido()));
        }

        // Recalculamos el global
        producto.recalcularStockGlobal();
        Producto productoGuardado = productoRepository.save(producto);

        // Registrar CargaInsumo con todos los datos logísticos
        CargaInsumo carga = CargaInsumo.builder()
                .productoId(productoId)
                .nombreProducto(productoGuardado.getNombre())
                .puntoDistribucionId(request.getCentroId())
                .nombreCentro(request.getNombreCentro())
                .numeroDeFactura(request.getNumeroDeFactura())
                .numeroDeControl(request.getNumeroDeControl())
                .chofer(request.getChofer())
                .idChofer(request.getIdChofer())
                .fechaDeRecepcion(request.getFechaDeRecepcion() != null ? request.getFechaDeRecepcion() : LocalDateTime.now())
                .fechaDeFacturacion(request.getFechaDeFacturacion())
                .litrajeDeFactura(request.getLitrajeDeFactura())
                .litrajeRecibido(request.getLitrajeRecibido())
                .observacion(request.getObservacion())
                .usuarioReceptor(usuarioReceptor)
                .build();

        cargaInsumoRepository.save(carga);

        return productoGuardado;
    }


    @Override
    public List<CargaInsumo> getHistorialCargas(String productoId) {
        return cargaInsumoRepository.findByProductoIdOrderByFechaDeRecepcionDesc(productoId);
    }
    @Override
    @Transactional
    public Producto transferirStock(String productoId, String origenId, String destinoId, String nombreDestino, Double cantidad) {
        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));

        Producto.StockCentro origen = producto.getInventarioPorCentro().stream()
                .filter(c -> c.getPuntoDistribucionId().equals(origenId))
                .findFirst()
                .orElseThrow(() -> new RuntimeException("El centro de origen no tiene este producto."));

        if (origen.getCantidad() < cantidad) {
            throw new RuntimeException("Stock físico insuficiente en el centro de origen para transferir.");
        }

        Producto.StockCentro destino = producto.getInventarioPorCentro().stream()
                .filter(c -> c.getPuntoDistribucionId().equals(destinoId))
                .findFirst()
                .orElse(null);

        // Restamos del origen
        origen.setCantidad(origen.getCantidad() - cantidad);

        // Sumamos al destino
        if (destino != null) {
            destino.setCantidad(destino.getCantidad() + cantidad);
        } else {
            producto.getInventarioPorCentro().add(new Producto.StockCentro(destinoId, nombreDestino, cantidad));
        }

        // Recalculamos global
        producto.recalcularStockGlobal();
        return productoRepository.save(producto);
    }
    @Override
// Método en el servicio
    public List<ProductoStockResponse> getStockPorPunto(String puntoId) {
        List<Producto> productos = productoRepository.findAll();
        return productos.stream()
                .map(p -> {
                    Producto.StockCentro centro = p.getInventarioPorCentro().stream()
                            .filter(c -> c.getPuntoDistribucionId().equals(puntoId))
                            .findFirst().orElse(null);
                    double stock = (centro != null) ? centro.getCantidad() : 0.0;
                    return new ProductoStockResponse(p.getId(), p.getNombre(), stock);
                })
                .collect(Collectors.toList());
    }


    // ========================================================================
    // MOTOR LÓGICO FIFO CON LOGS EXTREMOS (GANDOLA VS VENTAS)
    // ========================================================================
    @Override
    public Map<String, Object> obtenerTrazabilidad(String productoId, LocalDateTime inicio, LocalDateTime fin) {
        System.out.println("\n[BACKEND LOG] ===============================================");
        System.out.println("[BACKEND LOG] 🚀 INICIANDO ANÁLISIS DE TRAZABILIDAD FIFO");
        System.out.println("[BACKEND LOG] Producto ID: " + productoId);
        System.out.println("[BACKEND LOG] 📅 Rango de Búsqueda -> Desde: " + inicio + " | Hasta: " + fin);

        Producto producto = productoRepository.findById(productoId)
                .orElseThrow(() -> new RuntimeException("Producto no encontrado"));
        System.out.println("[BACKEND LOG] ✅ Producto encontrado: " + producto.getNombre());

        // 1. Traer cargas
        List<CargaInsumo> cargasEnRango = cargaInsumoRepository.findByProductoIdOrderByFechaDeRecepcionDesc(productoId).stream()
                .filter(c -> c.getFechaDeRecepcion() != null && !c.getFechaDeRecepcion().isBefore(inicio) && !c.getFechaDeRecepcion().isAfter(fin))
                .sorted(Comparator.comparing(CargaInsumo::getFechaDeRecepcion))
                .collect(Collectors.toList());

        System.out.println("[BACKEND LOG] 🚛 Cargas (Gandolas) encontradas en este rango: " + cargasEnRango.size());
        for (CargaInsumo c : cargasEnRango) {
            System.out.println("   -> Fac: " + c.getNumeroDeFactura() + " | Fecha: " + c.getFechaDeRecepcion() + " | Lts: " + c.getLitrajeRecibido());
        }

        // 2. Traer ventas
        List<Venta> ventasEnRango = ventaRepository.findAll().stream()
                .filter(v -> v.getProductoId().equals(productoId))
                .filter(v -> v.getFechaVenta() != null && !v.getFechaVenta().isBefore(inicio) && !v.getFechaVenta().isAfter(fin))
                .sorted(Comparator.comparing(Venta::getFechaVenta))
                .collect(Collectors.toList());

        System.out.println("[BACKEND LOG] 🧾 Ventas (Tickets) encontradas en este rango: " + ventasEnRango.size());

        List<Map<String, Object>> resultadoCargas = new ArrayList<>();
        int ventaIndex = 0;
        double ventaPendienteProcesar = 0.0;
        Venta ventaActual = null;

        // 3. Cruzar cargas con ventas
        for (CargaInsumo carga : cargasEnRango) {
            double stockCarga = carga.getLitrajeRecibido() != null ? carga.getLitrajeRecibido() : 0.0;
            double stockInicial = stockCarga;
            List<Map<String, Object>> ticketsDistribuidos = new ArrayList<>();
            LocalDateTime fechaAgotamiento = null;

            System.out.println("\n[BACKEND LOG] 🔄 Procesando Gandola Fac: " + carga.getNumeroDeFactura() + " | Stock Inicial: " + stockInicial);

            while (stockCarga > 0 && ventaIndex < ventasEnRango.size()) {
                if (ventaActual == null) {
                    ventaActual = ventasEnRango.get(ventaIndex);
                    ventaPendienteProcesar = ventaActual.getCantidadSolicitada() != null ? ventaActual.getCantidadSolicitada() : 0.0;
                }

                if (ventaPendienteProcesar <= 0) {
                    ventaIndex++;
                    ventaActual = null;
                    continue;
                }

                double aDescontar = Math.min(stockCarga, ventaPendienteProcesar);
                stockCarga -= aDescontar;
                ventaPendienteProcesar -= aDescontar;

                Map<String, Object> ticketInfo = new HashMap<>();
                ticketInfo.put("fechaVenta", ventaActual.getFechaVenta().toString());
                ticketInfo.put("guia", ventaActual.getNumeroGuia() != null ? ventaActual.getNumeroGuia() : "S/N");
                ticketInfo.put("beneficiario", ventaActual.getBeneficiarioNombre());
                ticketInfo.put("litrosDescontados", aDescontar);
                ticketsDistribuidos.add(ticketInfo);

                System.out.println("   --> 📉 Descontando " + aDescontar + " Lts para ticket: " + ventaActual.getNumeroGuia() + " (" + ventaActual.getBeneficiarioNombre() + ")");

                if (stockCarga == 0) {
                    fechaAgotamiento = ventaActual.getFechaVenta();
                    System.out.println("   --> ⚠️ GANDOLA AGOTADA EL: " + fechaAgotamiento);
                }

                if (ventaPendienteProcesar == 0) {
                    ventaIndex++;
                    ventaActual = null;
                }
            }

            Map<String, Object> cargaMap = new HashMap<>();
            cargaMap.put("factura", carga.getNumeroDeFactura());
            cargaMap.put("fechaRecepcion", carga.getFechaDeRecepcion().toString());
            cargaMap.put("litrosRecibidos", stockInicial);
            cargaMap.put("litrosSobrantes", stockCarga);
            cargaMap.put("fechaAgotamiento", fechaAgotamiento != null ? fechaAgotamiento.toString() : "AÚN CON STOCK");
            cargaMap.put("distribucion", ticketsDistribuidos);

            resultadoCargas.add(cargaMap);
        }

        Map<String, Object> response = new HashMap<>();
        response.put("producto", producto.getNombre());
        response.put("rango", inicio.toLocalDate() + " al " + fin.toLocalDate());
        response.put("cargas", resultadoCargas);

        System.out.println("[BACKEND LOG] ✅ PROCESO FINALIZADO. Enviando JSON al Frontend.");
        System.out.println("[BACKEND LOG] ===============================================\n");

        return response;
    }
}
