package com.superinter.reporte.service;

import java.time.LocalDate;
import java.util.List;

import com.superinter.reporte.dto.ProductoReporteResponse;
import com.superinter.reporte.dto.VentasDiariasResponse;
import com.superinter.reporte.repository.JdbcReporteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

/**
 * Reportes de ventas e inventario (RF-03, RF-12, RF-18, RF-21, RF-22).
 */
@Service
@RequiredArgsConstructor
public class ReporteService {

    private final JdbcReporteRepository reporteRepository;

    /** @param fecha día del reporte; {@code null} para hoy */
    public VentasDiariasResponse ventasDiarias(LocalDate fecha) {
        return reporteRepository.consultarVentasDiarias(fecha == null ? LocalDate.now() : fecha);
    }

    public List<ProductoReporteResponse> stockBajo(int umbral) {
        return reporteRepository.consultarStockBajo(umbral);
    }

    /** Desde hoy hasta dentro de los días indicados. No incluye los ya vencidos. */
    public List<ProductoReporteResponse> proximosAVencer(int dias) {
        LocalDate hoy = LocalDate.now();
        return reporteRepository.consultarProximosAVencer(hoy, hoy.plusDays(dias));
    }
}
