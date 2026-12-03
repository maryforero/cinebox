package co.edu.uts.cinebox.servicio;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.cinebox.modelo.Funcion;
import co.edu.uts.cinebox.repositorio.BoletaRepository;
import co.edu.uts.cinebox.repositorio.FuncionRepository;
import co.edu.uts.cinebox.repositorio.VentaConfiteriaRepository;

/** HU-16: ocupación e ingresos por película, función, fecha y confitería. Solo lectura (RN-44). */
@Service
public class ReporteService {

    static final int DIAS_MAXIMOS = 31;

    private final FuncionRepository funciones;
    private final BoletaRepository boletas;
    private final VentaConfiteriaRepository ventas;

    public ReporteService(FuncionRepository funciones, BoletaRepository boletas, VentaConfiteriaRepository ventas) {
        this.funciones = funciones;
        this.boletas = boletas;
        this.ventas = ventas;
    }

    /** Una fila del reporte por película. */
    public record FilaPelicula(String titulo, int funciones, long boletas, BigDecimal ingresos, BigDecimal ocupacion) {
        public String getTitulo() { return titulo; }
        public int getFunciones() { return funciones; }
        public long getBoletas() { return boletas; }
        public BigDecimal getIngresos() { return ingresos; }
        public BigDecimal getOcupacion() { return ocupacion; }
    }

    /** Totales del rango para las tarjetas del reporte (REQ-16.1). */
    public record Reporte(LocalDate desde, LocalDate hasta, BigDecimal ingresosBoletas, long boletas, BigDecimal ocupacionPromedio,
                          BigDecimal ingresosConfiteria, long ventasConfiteria, List<FilaPelicula> peliculas) {
        public LocalDate getDesde() { return desde; }
        public LocalDate getHasta() { return hasta; }
        public BigDecimal getIngresosBoletas() { return ingresosBoletas; }
        public long getBoletas() { return boletas; }
        public BigDecimal getOcupacionPromedio() { return ocupacionPromedio; }
        public BigDecimal getIngresosConfiteria() { return ingresosConfiteria; }
        public long getVentasConfiteria() { return ventasConfiteria; }
        public BigDecimal getTotal() { return ingresosBoletas.add(ingresosConfiteria); }
        public List<FilaPelicula> getPeliculas() { return peliculas; }
    }

    @Transactional(readOnly = true)
    public Reporte generar(LocalDate desde, LocalDate hasta, Integer idPelicula) {
        if (hasta.isBefore(desde)) {
            throw new ReglaNegocioException("La fecha final debe ser posterior a la inicial");
        }
        if (ChronoUnit.DAYS.between(desde, hasta) + 1 > DIAS_MAXIMOS) {
            throw new ReglaNegocioException("El rango puede ser de máximo " + DIAS_MAXIMOS + " días");
        }
        List<Funcion> delRango = funciones.programadasEntre(desde, hasta).stream()
                .filter(f -> idPelicula == null || f.getPelicula().getId().equals(idPelicula))
                .toList();
        // RN-43: solo boletas de reservas PAGADAS (consulta agregada con GROUP BY)
        Map<Integer, Object[]> vendidas = new HashMap<>();
        for (Object[] fila : boletas.vendidasPorFuncion(desde, hasta)) {
            vendidas.put((Integer) fila[0], fila);
        }
        Map<String, List<Funcion>> porPelicula = new LinkedHashMap<>();
        delRango.forEach(f -> porPelicula.computeIfAbsent(f.getPelicula().getTitulo(), t -> new ArrayList<>()).add(f));

        List<FilaPelicula> filas = new ArrayList<>();
        long totalBoletas = 0;
        BigDecimal totalIngresos = BigDecimal.ZERO;
        BigDecimal sumaOcupacion = BigDecimal.ZERO;
        for (var e : porPelicula.entrySet()) {
            long boletasPelicula = 0;
            BigDecimal ingresosPelicula = BigDecimal.ZERO;
            BigDecimal ocupacionPelicula = BigDecimal.ZERO;
            for (Funcion f : e.getValue()) {
                Object[] v = vendidas.get(f.getId());
                long cantidad = v == null ? 0 : (Long) v[1];
                BigDecimal ingresos = v == null ? BigDecimal.ZERO : (BigDecimal) v[2];
                BigDecimal ocupacion = ocupacion(cantidad, f.getSala().getCapacidad());     // RN-42
                boletasPelicula += cantidad;
                ingresosPelicula = ingresosPelicula.add(ingresos);
                ocupacionPelicula = ocupacionPelicula.add(ocupacion);
                sumaOcupacion = sumaOcupacion.add(ocupacion);
            }
            filas.add(new FilaPelicula(e.getKey(), e.getValue().size(), boletasPelicula, ingresosPelicula,
                    ocupacionPelicula.divide(BigDecimal.valueOf(e.getValue().size()), 1, RoundingMode.HALF_UP)));
            totalBoletas += boletasPelicula;
            totalIngresos = totalIngresos.add(ingresosPelicula);
        }
        filas.sort(Comparator.comparing(FilaPelicula::ingresos).reversed());           // REQ-16.2

        Object[] conf = ventas.totales(desde.atStartOfDay(), hasta.plusDays(1).atStartOfDay()).get(0);
        BigDecimal promedio = delRango.isEmpty() ? BigDecimal.ZERO
                : sumaOcupacion.divide(BigDecimal.valueOf(delRango.size()), 1, RoundingMode.HALF_UP);
        return new Reporte(desde, hasta, totalIngresos, totalBoletas, promedio,
                (BigDecimal) conf[0], (Long) conf[1], filas);
    }

    /** RN-42: ocupación = boletas pagadas ÷ sillas de la sala × 100. */
    static BigDecimal ocupacion(long vendidas, int capacidad) {
        return capacidad == 0 ? BigDecimal.ZERO
                : BigDecimal.valueOf(vendidas * 100).divide(BigDecimal.valueOf(capacidad), 1, RoundingMode.HALF_UP);
    }

    /** REQ-16.3: el mismo reporte en CSV (separado por punto y coma para que Excel en español lo abra bien). */
    public String csv(Reporte r) {
        StringBuilder sb = new StringBuilder("﻿Película;Funciones;Boletas;Ingresos;Ocupación promedio (%)\n");
        r.peliculas().forEach(f -> sb.append(f.titulo().replace(";", ",")).append(';').append(f.funciones()).append(';')
                .append(f.boletas()).append(';').append(f.ingresos().toBigInteger()).append(';').append(f.ocupacion()).append('\n'));
        sb.append("TOTAL BOLETAS;;").append(r.boletas()).append(';').append(r.ingresosBoletas().toBigInteger()).append(';')
                .append(r.ocupacionPromedio()).append('\n');
        sb.append("CONFITERÍA;;").append(r.ventasConfiteria()).append(';').append(r.ingresosConfiteria().toBigInteger()).append(";\n");
        sb.append("TOTAL GENERAL;;;").append(r.getTotal().toBigInteger()).append(";\n");
        return sb.toString();
    }
}
