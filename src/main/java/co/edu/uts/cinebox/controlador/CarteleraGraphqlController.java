package co.edu.uts.cinebox.controlador;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.List;

import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.MutationMapping;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.graphql.data.method.annotation.SchemaMapping;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Controller;

import co.edu.uts.cinebox.modelo.Funcion;
import co.edu.uts.cinebox.modelo.Genero;
import co.edu.uts.cinebox.modelo.Pelicula;
import co.edu.uts.cinebox.modelo.Reserva;
import co.edu.uts.cinebox.modelo.Sala;
import co.edu.uts.cinebox.modelo.Usuario;
import co.edu.uts.cinebox.repositorio.BoletaRepository;
import co.edu.uts.cinebox.servicio.FuncionService;
import co.edu.uts.cinebox.servicio.PeliculaService;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.ReservaService;
import co.edu.uts.cinebox.servicio.SalaService;
import co.edu.uts.cinebox.servicio.UsuarioService;

/**
 * HU-17: API GraphQL de CineBox. No es una API REST: hay un solo punto de entrada, /graphql,
 * y el cliente pide los campos que necesita. Usa los mismos servicios que la web (RN-45),
 * así que las reglas de reservas y cancelaciones son idénticas.
 */
@Controller
public class CarteleraGraphqlController {

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final PeliculaService peliculas;
    private final SalaService salas;
    private final FuncionService funciones;
    private final ReservaService reservas;
    private final UsuarioService usuarios;
    private final BoletaRepository boletas;

    public CarteleraGraphqlController(PeliculaService peliculas, SalaService salas, FuncionService funciones,
                                      ReservaService reservas, UsuarioService usuarios, BoletaRepository boletas) {
        this.peliculas = peliculas;
        this.salas = salas;
        this.funciones = funciones;
        this.reservas = reservas;
        this.usuarios = usuarios;
        this.boletas = boletas;
    }

    // Tipos de respuesta de la API (solo transportan datos hacia el cliente)
    public record FuncionCartelera(Integer id, String fecha, String hora, String sala, String formato, int precioBase,
                                   int sillasLibres, boolean agotada) {
    }

    public record PeliculaCartelera(Pelicula pelicula, List<FuncionCartelera> funciones) {
    }

    public record SillaEstado(Integer id, String etiqueta, String fila, int numero, String tipo, int precio, boolean ocupada) {
    }

    public record MapaFuncion(FuncionCartelera funcion, String pelicula, int filas, int columnas, List<SillaEstado> sillas) {
    }

    public record ReservaApi(Integer id, String codigo, String estado, String canal, int total, String pelicula, String fecha,
                             String hora, String sala, List<String> sillas, String venceEn) {
    }

    public record Ocupacion(Integer funcionId, int capacidad, int vendidas, int libres, double porcentaje) {
    }

    /** Respuesta UNAUTHORIZED de GraphQL (REQ-17.3). */
    public static class NoAutenticadoException extends RuntimeException {
        public NoAutenticadoException(String mensaje) {
            super(mensaje);
        }
    }

    // -----------------------------------------------------------------
    // Consultas públicas
    // -----------------------------------------------------------------

    @QueryMapping
    public List<Pelicula> peliculas() {
        return peliculas.listarActivas();
    }

    @QueryMapping
    public List<Sala> salas() {
        return salas.listar();
    }

    @QueryMapping
    public Pelicula pelicula(@Argument Integer id) {
        Pelicula p = peliculas.buscar(id);
        return p.isActiva() ? p : null;
    }

    @QueryMapping
    public List<PeliculaCartelera> cartelera(@Argument String fecha) {
        LocalDate dia;
        try {
            dia = fecha == null || fecha.isBlank() ? LocalDate.now() : LocalDate.parse(fecha);
        } catch (DateTimeParseException e) {
            throw new ReglaNegocioException("La fecha debe tener el formato AAAA-MM-DD");
        }
        return funciones.cartelera(dia, null).stream()
                .map(pc -> new PeliculaCartelera(pc.pelicula(), pc.funciones().stream()
                        .map(fd -> aCartelera(fd.funcion(), fd.libres())).toList()))
                .toList();
    }

    @QueryMapping
    public MapaFuncion sillasDisponibles(@Argument Integer funcionId) {
        ReservaService.MapaFuncion m = reservas.mapa(funcionId);
        List<SillaEstado> sillas = m.sala().getSillas().stream()
                .map(s -> new SillaEstado(s.getId(), s.getEtiqueta(), s.getFila(), s.getNumero(), s.getTipo(),
                        m.precios().get(s.getId()).intValue(), m.ocupadas().contains(s.getId())))
                .toList();
        return new MapaFuncion(aCartelera(m.funcion(), m.getLibres()), m.funcion().getPelicula().getTitulo(),
                m.sala().getFilas(), m.sala().getColumnas(), sillas);
    }

    // -----------------------------------------------------------------
    // Cliente autenticado
    // -----------------------------------------------------------------

    @QueryMapping
    public List<ReservaApi> misReservas() {
        return reservas.deCliente(exigir("CLIENTE")).stream().map(this::aApi).toList();
    }

    @MutationMapping
    public ReservaApi reservarSillas(@Argument Integer funcionId, @Argument List<Integer> sillas) {
        Reserva r = reservas.reservar(exigir("CLIENTE"), funcionId, sillas, Reserva.CANAL_API);
        return aApi(reservas.buscar(r.getId()));
    }

    @MutationMapping
    public ReservaApi cancelarReserva(@Argument Integer reservaId) {
        Usuario cliente = exigir("CLIENTE");
        reservas.cancelar(reservaId, cliente);
        return aApi(reservas.buscar(reservaId));
    }

    // -----------------------------------------------------------------
    // Gerente
    // -----------------------------------------------------------------

    @QueryMapping
    public Ocupacion ocupacionFuncion(@Argument Integer funcionId) {
        exigir("GERENTE");
        Funcion f = funciones.buscar(funcionId);
        int capacidad = f.getSala().getCapacidad();
        int vendidas = (int) boletas.vendidas(funcionId);
        double porcentaje = capacidad == 0 ? 0 : Math.round(vendidas * 1000.0 / capacidad) / 10.0;
        return new Ocupacion(funcionId, capacidad, vendidas, capacidad - vendidas, porcentaje);
    }

    // -----------------------------------------------------------------
    // Campos calculados de los tipos Pelicula y Sala
    // -----------------------------------------------------------------

    @SchemaMapping(typeName = "Pelicula", field = "clasificacion")
    public String clasificacion(Pelicula p) {
        return p.getClasificacion().getNombre();
    }

    @SchemaMapping(typeName = "Pelicula", field = "generos")
    public List<String> generos(Pelicula p) {
        return p.getGeneros().stream().map(Genero::getNombre).toList();
    }

    @SchemaMapping(typeName = "Sala", field = "tipo")
    public String tipo(Sala s) {
        return s.getTipo().getNombre();
    }

    // -----------------------------------------------------------------

    /** REQ-17.3: sin la sesión del rol pedido, la API responde UNAUTHORIZED. */
    private Usuario exigir(String rol) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        boolean tieneRol = auth != null && auth.isAuthenticated()
                && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_" + rol));
        if (!tieneRol) {
            throw new NoAutenticadoException("Debes iniciar sesión como " + (rol.equals("CLIENTE") ? "Cliente" : "Gerente"));
        }
        return usuarios.buscarPorCorreo(auth.getName());
    }

    private static FuncionCartelera aCartelera(Funcion f, int libres) {
        return new FuncionCartelera(f.getId(), f.getFecha().toString(), f.getHoraInicio().format(HORA), f.getSala().getNombre(),
                f.getFormato(), f.getPrecioBase().intValue(), libres, libres <= 0);
    }

    private ReservaApi aApi(Reserva r) {
        Funcion f = r.getFuncion();
        return new ReservaApi(r.getId(), r.getCodigo(), r.getEstado(), r.getCanal(), r.getTotal().intValue(),
                f.getPelicula().getTitulo(), f.getFecha().toString(), f.getHoraInicio().format(HORA), f.getSala().getNombre(),
                r.getBoletas().stream().map(b -> b.getSilla().getEtiqueta()).toList(),
                r.getVenceEn() == null ? null : r.getVenceEn().toString());
    }
}
