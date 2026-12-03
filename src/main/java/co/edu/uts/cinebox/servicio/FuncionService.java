package co.edu.uts.cinebox.servicio;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.cinebox.dto.FuncionForm;
import co.edu.uts.cinebox.modelo.Funcion;
import co.edu.uts.cinebox.modelo.Pelicula;
import co.edu.uts.cinebox.modelo.Sala;
import co.edu.uts.cinebox.modelo.Silla;
import co.edu.uts.cinebox.repositorio.BoletaRepository;
import co.edu.uts.cinebox.repositorio.FuncionRepository;
import co.edu.uts.cinebox.repositorio.PeliculaRepository;
import co.edu.uts.cinebox.repositorio.SalaRepository;

/** HU-07 (programar funciones sin cruces) y HU-08 (cartelera por fecha). */
@Service
public class FuncionService {

    static final int MINUTOS_LIMPIEZA = 20;                       // RN-16
    static final LocalTime PRIMERA_HORA = LocalTime.of(10, 0);
    static final LocalTime ULTIMA_HORA = LocalTime.of(22, 30);
    static final int DIAS_MAXIMOS = 30;
    static final int DIAS_CARTELERA = 7;                          // HU-08: hoy y los próximos 6 días
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("h:mm a");

    private final FuncionRepository funciones;
    private final PeliculaRepository peliculas;
    private final SalaRepository salas;
    private final BoletaRepository boletas;
    private final AuditoriaService auditoria;
    private final BigDecimal recargoPreferencial;

    public FuncionService(FuncionRepository funciones, PeliculaRepository peliculas, SalaRepository salas,
                          BoletaRepository boletas, AuditoriaService auditoria,
                          @Value("${cinebox.recargo-preferencial}") BigDecimal recargoPreferencial) {
        this.funciones = funciones;
        this.peliculas = peliculas;
        this.salas = salas;
        this.boletas = boletas;
        this.auditoria = auditoria;
        this.recargoPreferencial = recargoPreferencial;
    }

    /** Fila de la cartelera: una función con sus sillas libres. */
    public record FuncionDisponible(Funcion funcion, int libres) {
        public Funcion getFuncion() { return funcion; }
        public int getLibres() { return libres; }
        public boolean isAgotada() { return libres <= 0; }
    }

    /** Película de la cartelera con sus funciones del día. */
    public record PeliculaEnCartelera(Pelicula pelicula, List<FuncionDisponible> funciones) {
        public Pelicula getPelicula() { return pelicula; }
        public List<FuncionDisponible> getFunciones() { return funciones; }
    }

    // -----------------------------------------------------------------
    // HU-07: programar funciones
    // -----------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Funcion> listarDesde(LocalDate desde) {
        return funciones.listarDesde(desde);
    }

    @Transactional
    public Funcion programar(FuncionForm form) {
        LocalDate hoy = LocalDate.now();
        if (form.getFecha().isBefore(hoy) || form.getFecha().isAfter(hoy.plusDays(DIAS_MAXIMOS))) {
            throw new ReglaNegocioException("fecha", "La fecha debe estar entre hoy y los próximos " + DIAS_MAXIMOS + " días");
        }
        if (form.getHoraInicio().isBefore(PRIMERA_HORA) || form.getHoraInicio().isAfter(ULTIMA_HORA)) {
            throw new ReglaNegocioException("horaInicio", "La hora de inicio debe estar entre las 10:00 a. m. y las 10:30 p. m.");
        }
        if (LocalDateTime.of(form.getFecha(), form.getHoraInicio()).isBefore(LocalDateTime.now())) {
            throw new ReglaNegocioException("horaInicio", "La función no puede empezar en el pasado");
        }
        Pelicula pelicula = peliculas.findById(form.getIdPelicula())
                .filter(Pelicula::isActiva)
                .orElseThrow(() -> new ReglaNegocioException("idPelicula", "Selecciona una película activa"));
        Sala sala = salas.findById(form.getIdSala())
                .filter(Sala::isActiva)
                .orElseThrow(() -> new ReglaNegocioException("idSala", "Selecciona una sala activa"));

        Funcion nueva = new Funcion();
        nueva.setPelicula(pelicula);
        nueva.setSala(sala);
        nueva.setFecha(form.getFecha());
        nueva.setHoraInicio(form.getHoraInicio());
        nueva.setHoraFin(form.getHoraInicio().plusMinutes(pelicula.getDuracionMin() + MINUTOS_LIMPIEZA));   // RN-16
        nueva.setFormato(form.getFormato());
        nueva.setPrecioBase(form.getPrecioBase());

        // RN-17: no se cruza con otra función de la misma sala (se revisa el día anterior por las que pasan medianoche)
        for (Funcion otra : funciones.programadasDeSala(sala.getId(), form.getFecha().minusDays(1), form.getFecha().plusDays(1))) {
            if (seCruzan(nueva.getInicio(), nueva.getFin(), otra.getInicio(), otra.getFin())) {
                throw new ReglaNegocioException("horaInicio", "La sala ya tiene una función entre las "
                        + otra.getHoraInicio().format(HORA) + " y las " + otra.getHoraFin().format(HORA)
                        + " («" + otra.getPelicula().getTitulo() + "»)");
            }
        }
        Funcion guardada = funciones.save(nueva);
        auditoria.registrar("CREAR_FUNCION", "funcion", guardada.getId(), pelicula.getTitulo() + " · " + sala.getNombre()
                + " · " + form.getFecha() + " " + form.getHoraInicio());
        return guardada;
    }

    /** Dos intervalos [inicio, fin) se cruzan si cada uno empieza antes de que termine el otro. */
    static boolean seCruzan(LocalDateTime inicioA, LocalDateTime finA, LocalDateTime inicioB, LocalDateTime finB) {
        return inicioA.isBefore(finB) && inicioB.isBefore(finA);
    }

    /** RN-19: una función con boletas vendidas no se puede cancelar. */
    @Transactional
    public void cancelar(Integer idFuncion) {
        Funcion f = buscar(idFuncion);
        if (boletas.vendidas(idFuncion) > 0) {
            throw new ReglaNegocioException("No se puede cancelar: la función ya tiene boletas vendidas");
        }
        f.setEstado(Funcion.CANCELADA);
        auditoria.registrar("CANCELAR_FUNCION", "funcion", idFuncion, f.getPelicula().getTitulo());
    }

    @Transactional(readOnly = true)
    public Funcion buscar(Integer id) {
        return funciones.buscarCompleta(id).orElseThrow(() -> new ReglaNegocioException("La función no existe"));
    }

    // -----------------------------------------------------------------
    // HU-08: cartelera
    // -----------------------------------------------------------------

    /** Días que se pueden consultar en la cartelera: hoy y los siguientes. */
    public List<LocalDate> diasCartelera() {
        List<LocalDate> dias = new ArrayList<>();
        for (int i = 0; i < DIAS_CARTELERA; i++) {
            dias.add(LocalDate.now().plusDays(i));
        }
        return dias;
    }

    /** RN-20 y RN-21: solo funciones que no han empezado, con sus sillas libres. */
    @Transactional(readOnly = true)
    public List<PeliculaEnCartelera> cartelera(LocalDate fecha, Integer idGenero) {
        LocalDateTime ahora = LocalDateTime.now();
        List<Funcion> delDia = funciones.cartelera(fecha).stream()
                .filter(f -> f.getInicio().isAfter(ahora))
                .filter(f -> idGenero == null || f.getPelicula().getGeneros().stream().anyMatch(g -> g.getId().equals(idGenero)))
                .toList();
        Map<Integer, Long> ocupadas = new HashMap<>();
        if (!delDia.isEmpty()) {
            for (Object[] fila : boletas.ocupadasPorFuncion(delDia.stream().map(Funcion::getId).toList())) {
                ocupadas.put((Integer) fila[0], (Long) fila[1]);
            }
        }
        Map<Pelicula, List<FuncionDisponible>> porPelicula = new LinkedHashMap<>();
        for (Funcion f : delDia) {
            int libres = f.getSala().getCapacidad() - ocupadas.getOrDefault(f.getId(), 0L).intValue();
            porPelicula.computeIfAbsent(f.getPelicula(), p -> new ArrayList<>()).add(new FuncionDisponible(f, libres));
        }
        return porPelicula.entrySet().stream().map(e -> new PeliculaEnCartelera(e.getKey(), e.getValue())).toList();
    }

    // -----------------------------------------------------------------
    // RN-18: precio de cada silla
    // -----------------------------------------------------------------

    /** Precio base + recargo del tipo de sala (VIP) + recargo de silla preferencial. */
    public BigDecimal precioSilla(Funcion funcion, Silla silla) {
        BigDecimal precio = funcion.getPrecioBase().add(BigDecimal.valueOf(funcion.getSala().getTipo().getRecargo()));
        return Silla.PREFERENCIAL.equals(silla.getTipo()) ? precio.add(recargoPreferencial) : precio;
    }
}
