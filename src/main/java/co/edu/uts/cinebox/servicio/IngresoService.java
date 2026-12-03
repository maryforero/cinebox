package co.edu.uts.cinebox.servicio;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.cinebox.modelo.Boleta;
import co.edu.uts.cinebox.modelo.Funcion;
import co.edu.uts.cinebox.repositorio.BoletaRepository;

/** HU-13: el Taquillero valida el código QR de la boleta en la entrada de la sala. */
@Service
public class IngresoService {

    static final int MINUTOS_ANTES = 30;      // RN-36
    static final int MINUTOS_DESPUES = 20;    // RN-36
    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("h:mm a");

    private final BoletaRepository boletas;
    private final AuditoriaService auditoria;

    public IngresoService(BoletaRepository boletas, AuditoriaService auditoria) {
        this.boletas = boletas;
        this.auditoria = auditoria;
    }

    /** Resultado que ve el Taquillero: verde si puede entrar, rojo si no. */
    public record Resultado(boolean valido, String mensaje, Boleta boleta) {
        public boolean isValido() { return valido; }
        public String getMensaje() { return mensaje; }
        public Boleta getBoleta() { return boleta; }
    }

    @Transactional
    public Resultado validar(String codigo) {
        String limpio = codigo == null ? "" : codigo.trim();
        Boleta b = limpio.isEmpty() ? null : boletas.buscarParaIngreso(limpio).orElse(null);
        if (b == null) {                                                             // REQ-13.3
            return rechazar(null, "Boleta no válida", limpio);
        }
        if (!b.getReserva().isPagada() || b.getOcupa() == null) {                    // RN-37
            return rechazar(b, "Boleta anulada: la reserva está " + b.getReserva().getEstado().toLowerCase(), limpio);
        }
        if (b.isUsada()) {                                                           // REQ-13.2
            return rechazar(b, "Boleta usada a las " + b.getFechaIngreso().format(HORA), limpio);
        }
        Funcion f = b.getFuncion();
        LocalDateTime ahora = LocalDateTime.now();
        LocalDateTime desde = f.getInicio().minusMinutes(MINUTOS_ANTES);
        LocalDateTime hasta = f.getInicio().plusMinutes(MINUTOS_DESPUES);
        if (ahora.isBefore(desde) || ahora.isAfter(hasta)) {                          // RN-36
            return rechazar(b, "Fuera del horario de ingreso: esta boleta se valida el "
                    + f.getFecha().format(DateTimeFormatter.ofPattern("d/MM")) + " entre las " + desde.format(HORA)
                    + " y las " + hasta.format(HORA), limpio);
        }
        b.marcarIngreso();                                                           // REQ-13.1
        auditoria.registrar("INGRESO", "boleta", b.getId(), f.getPelicula().getTitulo() + " · " + f.getSala().getNombre()
                + " · silla " + b.getSilla().getEtiqueta());
        return new Resultado(true, "Puede ingresar", b);
    }

    private Resultado rechazar(Boleta b, String mensaje, String codigo) {
        auditoria.registrar("INGRESO_RECHAZADO", "boleta", b != null ? b.getId() : null, mensaje + " · " + codigo);
        return new Resultado(false, mensaje, b);
    }
}
