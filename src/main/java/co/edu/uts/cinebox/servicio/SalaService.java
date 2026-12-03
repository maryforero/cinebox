package co.edu.uts.cinebox.servicio;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.cinebox.dto.SalaForm;
import co.edu.uts.cinebox.modelo.Sala;
import co.edu.uts.cinebox.modelo.Silla;
import co.edu.uts.cinebox.modelo.TipoSala;
import co.edu.uts.cinebox.repositorio.SalaRepository;
import co.edu.uts.cinebox.repositorio.TipoSalaRepository;

/** HU-06: registro de salas y generación automática de su mapa de sillas. */
@Service
public class SalaService {

    private final SalaRepository salas;
    private final TipoSalaRepository tipos;
    private final AuditoriaService auditoria;

    public SalaService(SalaRepository salas, TipoSalaRepository tipos, AuditoriaService auditoria) {
        this.salas = salas;
        this.tipos = tipos;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<Sala> listar() {
        return salas.listarTodas();
    }

    @Transactional(readOnly = true)
    public Sala buscarConSillas(Integer id) {
        return salas.buscarConSillas(id).orElseThrow(() -> new ReglaNegocioException("La sala no existe"));
    }

    @Transactional(readOnly = true)
    public List<TipoSala> tipos() {
        return tipos.findAllByOrderByIdAsc();
    }

    @Transactional
    public Sala guardar(SalaForm form) {
        String nombre = form.getNombre().trim();
        boolean nueva = form.getId() == null;
        boolean repetida = nueva ? salas.existsByNombreIgnoreCase(nombre)
                : salas.existsByNombreIgnoreCaseAndIdNot(nombre, form.getId());
        if (repetida) {
            throw new ReglaNegocioException("nombre", "Ya existe una sala con ese nombre");
        }
        if (form.getFilasPreferenciales() > form.getFilas()) {
            throw new ReglaNegocioException("filasPreferenciales", "No puede haber más filas preferenciales que filas");
        }
        TipoSala tipo = tipos.findById(form.getIdTipo())
                .orElseThrow(() -> new ReglaNegocioException("idTipo", "El tipo de sala no existe"));

        Sala s = nueva ? new Sala() : buscarConSillas(form.getId());
        boolean cambiaMapa = nueva || s.getFilas() != form.getFilas() || s.getColumnas() != form.getColumnas()
                || s.getFilasPreferenciales() != form.getFilasPreferenciales();
        if (!nueva && cambiaMapa) {                                      // RN-15 / REQ-06.3
            if (salas.contarFuncionesFuturas(s.getId()) > 0) {
                throw new ReglaNegocioException("filas", "La sala tiene funciones programadas: no se puede cambiar su tamaño");
            }
            if (salas.contarFunciones(s.getId()) > 0) {
                throw new ReglaNegocioException("filas", "La sala ya tuvo funciones: sus sillas tienen historial y no se regeneran");
            }
        }
        s.setNombre(nombre);
        s.setTipo(tipo);
        s.setActiva(form.isActiva());
        if (cambiaMapa) {
            if (!nueva) {
                // Primero se borran las sillas viejas para no chocar con la restricción única (sala, fila, número)
                s.getSillas().clear();
                salas.saveAndFlush(s);
            }
            s.setFilas(form.getFilas());
            s.setColumnas(form.getColumnas());
            s.setFilasPreferenciales(form.getFilasPreferenciales());
            s.getSillas().addAll(generarSillas(form.getFilas(), form.getColumnas(), form.getFilasPreferenciales()));
        }
        Sala guardada = salas.save(s);
        auditoria.registrar(nueva ? "CREAR_SALA" : "EDITAR_SALA", "sala", guardada.getId(),
                nombre + ": " + guardada.getFilas() + " x " + guardada.getColumnas() + " = " + guardada.getCapacidad() + " sillas");
        return guardada;
    }

    /**
     * RN-13: filas con letras desde A y sillas numeradas desde 1.
     * RN-14: las últimas N filas son preferenciales.
     */
    static List<Silla> generarSillas(int filas, int columnas, int filasPreferenciales) {
        List<Silla> sillas = new java.util.ArrayList<>(filas * columnas);
        for (int f = 0; f < filas; f++) {
            String letra = String.valueOf((char) ('A' + f));
            String tipo = f >= filas - filasPreferenciales ? Silla.PREFERENCIAL : Silla.GENERAL;
            for (int n = 1; n <= columnas; n++) {
                sillas.add(new Silla(letra, n, tipo));
            }
        }
        return sillas;
    }
}
