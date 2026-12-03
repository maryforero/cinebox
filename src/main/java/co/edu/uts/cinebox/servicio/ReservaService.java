package co.edu.uts.cinebox.servicio;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.cinebox.modelo.Boleta;
import co.edu.uts.cinebox.modelo.Funcion;
import co.edu.uts.cinebox.modelo.Reserva;
import co.edu.uts.cinebox.modelo.Sala;
import co.edu.uts.cinebox.modelo.Silla;
import co.edu.uts.cinebox.modelo.Usuario;
import co.edu.uts.cinebox.repositorio.BoletaRepository;
import co.edu.uts.cinebox.repositorio.FuncionRepository;
import co.edu.uts.cinebox.repositorio.PerfilRepository;
import co.edu.uts.cinebox.repositorio.ReservaRepository;
import co.edu.uts.cinebox.repositorio.SalaRepository;

/** HU-09 (reservar), HU-10 (pagar), HU-11 (cancelar) y HU-12 (venta en taquilla). */
@Service
public class ReservaService {

    static final int MAX_SILLAS = 8;                       // HU-09
    static final int MINUTOS_ANTES_RESERVA_WEB = 15;       // RN-23
    static final int MINUTOS_DESPUES_TAQUILLA = 10;        // RN-34
    static final int HORAS_ANTES_CANCELAR = 2;             // RN-29
    static final String SILLA_TOMADA = "Alguien tomó una de las sillas que elegiste. Revisa el mapa y elige de nuevo.";
    private static final String LETRAS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom AZAR = new SecureRandom();

    private final ReservaRepository reservas;
    private final FuncionRepository funciones;
    private final BoletaRepository boletas;
    private final SalaRepository salas;
    private final PerfilRepository perfiles;
    private final FuncionService funcionService;
    private final AuditoriaService auditoria;
    private final CorreoService correo;
    private final int minutosBloqueo;

    public ReservaService(ReservaRepository reservas, FuncionRepository funciones, BoletaRepository boletas,
                          SalaRepository salas, PerfilRepository perfiles, FuncionService funcionService,
                          AuditoriaService auditoria, CorreoService correo,
                          @Value("${cinebox.minutos-bloqueo-reserva}") int minutosBloqueo) {
        this.reservas = reservas;
        this.funciones = funciones;
        this.boletas = boletas;
        this.salas = salas;
        this.perfiles = perfiles;
        this.funcionService = funcionService;
        this.auditoria = auditoria;
        this.correo = correo;
        this.minutosBloqueo = minutosBloqueo;
    }

    /** Lo que necesita la pantalla del mapa: función, sala con sillas, sillas ocupadas y precios. */
    public record MapaFuncion(Funcion funcion, Sala sala, Set<Integer> ocupadas, Map<Integer, BigDecimal> precios) {
        public Funcion getFuncion() { return funcion; }
        public Sala getSala() { return sala; }
        public Set<Integer> getOcupadas() { return ocupadas; }
        public Map<Integer, BigDecimal> getPrecios() { return precios; }
        public int getLibres() { return sala.getCapacidad() - ocupadas.size(); }
    }

    @Transactional(readOnly = true)
    public MapaFuncion mapa(Integer idFuncion) {
        Funcion f = funcionService.buscar(idFuncion);
        Sala sala = salas.buscarConSillas(f.getSala().getId()).orElseThrow();
        Map<Integer, BigDecimal> precios = sala.getSillas().stream()
                .collect(Collectors.toMap(Silla::getId, s -> funcionService.precioSilla(f, s)));
        return new MapaFuncion(f, sala, new HashSet<>(boletas.sillasOcupadas(idFuncion)), precios);
    }

    // -----------------------------------------------------------------
    // HU-09: reservar (cliente, en línea) y HU-12: vender (taquilla)
    // -----------------------------------------------------------------

    /** REQ-09.2: crea una reserva PENDIENTE que bloquea las sillas unos minutos. */
    @Transactional
    public Reserva reservar(Usuario cliente, Integer idFuncion, List<Integer> idsSillas) {
        return reservar(cliente, idFuncion, idsSillas, Reserva.CANAL_WEB);
    }

    /** Misma reserva desde otro canal: la web o la API GraphQL (RN-46). */
    @Transactional
    public Reserva reservar(Usuario cliente, Integer idFuncion, List<Integer> idsSillas, String canal) {
        Funcion f = validarFuncion(idFuncion, LocalDateTime.now().plusMinutes(MINUTOS_ANTES_RESERVA_WEB),
                "Ya no se puede reservar: faltan menos de " + MINUTOS_ANTES_RESERVA_WEB + " minutos para la función");
        int edadMinima = f.getPelicula().getClasificacion().getEdadMinima();
        if (edadMinima > 0) {                                                       // RN-25
            int edad = perfiles.findByUsuarioId(cliente.getId()).map(p -> p.getEdad()).orElse(0);
            if (edad < edadMinima) {
                throw new ReglaNegocioException("Esta película es para mayores de " + edadMinima + " años");
            }
        }
        Reserva r = crear(f, idsSillas, Reserva.PENDIENTE, canal);
        r.setUsuario(cliente);
        r.setVenceEn(LocalDateTime.now().plusMinutes(minutosBloqueo));
        guardar(r);
        auditoria.registrarPara(cliente, "CREAR_RESERVA", "reserva", r.getId(),
                r.getCodigo() + " · " + f.getPelicula().getTitulo() + " · sillas " + r.getSillasTexto());
        return r;
    }

    /** HU-12: venta en taquilla, pagada de una vez (mismas reglas de sillas que la web, RN-32). */
    @Transactional
    public Reserva venderEnTaquilla(Integer idFuncion, List<Integer> idsSillas, String medio, BigDecimal recibido) {
        Funcion f = validarFuncion(idFuncion, LocalDateTime.now().minusMinutes(MINUTOS_DESPUES_TAQUILLA),
                "La función empezó hace más de " + MINUTOS_DESPUES_TAQUILLA + " minutos");
        Reserva r = crear(f, idsSillas, Reserva.PAGADA, Reserva.CANAL_TAQUILLA);
        validarPagoEfectivo(medio, recibido, r.getTotal());
        guardar(r);
        auditoria.registrar("VENTA_TAQUILLA", "reserva", r.getId(), r.getCodigo() + " · " + medio + " · sillas "
                + r.getSillasTexto() + " · $" + r.getTotal().toBigInteger());
        return r;
    }

    private Funcion validarFuncion(Integer idFuncion, LocalDateTime limite, String mensajeTarde) {
        funciones.bloquear(idFuncion)                                                // bloqueo pesimista de la función
                .orElseThrow(() -> new ReglaNegocioException("La función no existe"));
        Funcion f = funcionService.buscar(idFuncion);
        if (!f.isProgramada()) {
            throw new ReglaNegocioException("La función fue cancelada");
        }
        if (f.getInicio().isBefore(limite)) {
            throw new ReglaNegocioException(mensajeTarde);
        }
        return f;
    }

    private Reserva crear(Funcion f, List<Integer> idsSillas, String estado, String canal) {
        if (idsSillas == null || idsSillas.isEmpty()) {
            throw new ReglaNegocioException("Elige al menos una silla");
        }
        Set<Integer> elegidas = new HashSet<>(idsSillas);
        if (elegidas.size() > MAX_SILLAS) {
            throw new ReglaNegocioException("Puedes elegir máximo " + MAX_SILLAS + " sillas por reserva");
        }
        Sala sala = salas.buscarConSillas(f.getSala().getId()).orElseThrow();
        Map<Integer, Silla> sillasSala = sala.getSillas().stream().collect(Collectors.toMap(Silla::getId, Function.identity()));
        if (!sillasSala.keySet().containsAll(elegidas)) {
            throw new ReglaNegocioException("Alguna silla no pertenece a esta sala");
        }
        Set<Integer> ocupadas = new HashSet<>(boletas.sillasOcupadas(f.getId()));
        if (elegidas.stream().anyMatch(ocupadas::contains)) {                       // REQ-09.3
            throw new ReglaNegocioException(SILLA_TOMADA);
        }
        Reserva r = new Reserva();
        r.setCodigo(nuevoCodigo());
        r.setFuncion(f);
        r.setEstado(estado);
        r.setCanal(canal);
        BigDecimal total = BigDecimal.ZERO;
        for (Integer id : idsSillas.stream().distinct().sorted().toList()) {
            Silla s = sillasSala.get(id);
            BigDecimal precio = funcionService.precioSilla(f, s);
            r.getBoletas().add(new Boleta(r, s, precio));
            total = total.add(precio);
        }
        r.setTotal(total);
        return r;
    }

    /** La restricción única de la base es la última defensa contra vender dos veces la misma silla. */
    private void guardar(Reserva r) {
        try {
            reservas.saveAndFlush(r);
        } catch (DataIntegrityViolationException e) {
            throw new ReglaNegocioException(SILLA_TOMADA);
        }
    }

    private String nuevoCodigo() {
        String codigo;
        do {
            StringBuilder sb = new StringBuilder("CB");
            for (int i = 0; i < 6; i++) {
                sb.append(LETRAS.charAt(AZAR.nextInt(LETRAS.length())));
            }
            codigo = sb.toString();
        } while (reservas.existsByCodigo(codigo));
        return codigo;
    }

    // -----------------------------------------------------------------
    // HU-10: pagar (simulado) y HU-11: cancelar
    // -----------------------------------------------------------------

    /** RN-26: pago simulado; no se piden ni guardan datos de tarjetas. Devuelve si salió el correo. */
    @Transactional
    public boolean pagar(Integer idReserva, Usuario cliente, String medio) {
        Reserva r = propia(idReserva, cliente);
        if (!r.isPendiente()) {
            throw new ReglaNegocioException("Esta reserva no está pendiente de pago");
        }
        if (r.getVenceEn().isBefore(LocalDateTime.now())) {                          // REQ-10.3
            vencer(r);
            throw new ReglaNegocioException("Tu reserva venció, selecciona de nuevo tus sillas");
        }
        r.setEstado(Reserva.PAGADA);
        r.setVenceEn(null);
        auditoria.registrarPara(cliente, "PAGO_RESERVA", "reserva", r.getId(), r.getCodigo() + " · " + medio
                + " · $" + r.getTotal().toBigInteger());
        return correo.enviarBoletas(r, cliente.getCorreo());
    }

    /** HU-12: el Taquillero cobra una reserva pendiente que el cliente hizo en línea. */
    @Transactional
    public Reserva cobrarEnTaquilla(Integer idReserva, String medio, BigDecimal recibido) {
        Reserva r = reservas.buscarCompleta(idReserva).orElseThrow(() -> new ReglaNegocioException("La reserva no existe"));
        if (!r.isPendiente() || r.getVenceEn().isBefore(LocalDateTime.now())) {
            throw new ReglaNegocioException("La reserva " + r.getCodigo() + " ya no está pendiente");
        }
        validarPagoEfectivo(medio, recibido, r.getTotal());
        r.setEstado(Reserva.PAGADA);
        r.setVenceEn(null);
        auditoria.registrar("COBRO_TAQUILLA", "reserva", r.getId(), r.getCodigo() + " · " + medio);
        return r;
    }

    /** RN-29 a RN-31: cancelar hasta 2 horas antes; solo el dueño. */
    @Transactional
    public void cancelar(Integer idReserva, Usuario cliente) {
        Reserva r = propia(idReserva, cliente);
        if (!r.isPendiente() && !r.isPagada()) {
            throw new ReglaNegocioException("Esta reserva ya no se puede cancelar");
        }
        if (!sePuedeCancelar(r)) {
            throw new ReglaNegocioException("Solo se puede cancelar hasta " + HORAS_ANTES_CANCELAR + " horas antes de la función");
        }
        boolean estabaPagada = r.isPagada();
        r.setEstado(Reserva.CANCELADA);
        r.getBoletas().forEach(Boleta::anular);
        auditoria.registrarPara(cliente, "CANCELAR_RESERVA", "reserva", r.getId(), r.getCodigo()
                + (estabaPagada ? " · reembolso simulado de $" + r.getTotal().toBigInteger() : ""));
    }

    public boolean sePuedeCancelar(Reserva r) {
        return (r.isPendiente() || r.isPagada())
                && LocalDateTime.now().isBefore(r.getFuncion().getInicio().minusHours(HORAS_ANTES_CANCELAR));
    }

    private void validarPagoEfectivo(String medio, BigDecimal recibido, BigDecimal total) {
        if ("EFECTIVO".equals(medio) && (recibido == null || recibido.compareTo(total) < 0)) {
            throw new ReglaNegocioException("El valor recibido en efectivo debe cubrir el total de $" + total.toBigInteger());
        }
    }

    private void vencer(Reserva r) {
        r.setEstado(Reserva.VENCIDA);
        r.getBoletas().forEach(Boleta::anular);
    }

    // -----------------------------------------------------------------
    // Consultas
    // -----------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Reserva> deCliente(Usuario cliente) {
        return reservas.deUsuario(cliente.getId());
    }

    /** RN-30: un cliente solo ve y maneja sus propias reservas. */
    @Transactional(readOnly = true)
    public Reserva propia(Integer idReserva, Usuario cliente) {
        Reserva r = reservas.buscarCompleta(idReserva).orElseThrow(() -> new ReglaNegocioException("La reserva no existe"));
        if (r.getUsuario() == null || !r.getUsuario().getId().equals(cliente.getId())) {
            throw new AccesoDenegadoException();
        }
        return r;
    }

    @Transactional(readOnly = true)
    public Reserva buscar(Integer idReserva) {
        return reservas.buscarCompleta(idReserva).orElseThrow(() -> new ReglaNegocioException("La reserva no existe"));
    }

    @Transactional(readOnly = true)
    public Reserva buscarPorCodigo(String codigo) {
        return reservas.buscarPorCodigo(codigo.trim())
                .orElseThrow(() -> new ReglaNegocioException("No existe una reserva con el código " + codigo.trim().toUpperCase()));
    }

    /** REQ-09.5: cada minuto, las reservas pendientes vencidas liberan sus sillas. */
    @Scheduled(fixedDelay = 60_000, initialDelay = 30_000)
    @Transactional
    public void vencerPendientes() {
        LocalDateTime ahora = LocalDateTime.now();
        reservas.liberarSillasVencidas(ahora);
        reservas.marcarVencidas(ahora);
    }

    /** Se lanza cuando alguien intenta manejar una reserva ajena; responde con la página 403 (RN-30). */
    @org.springframework.web.bind.annotation.ResponseStatus(org.springframework.http.HttpStatus.FORBIDDEN)
    public static class AccesoDenegadoException extends RuntimeException {
    }
}
