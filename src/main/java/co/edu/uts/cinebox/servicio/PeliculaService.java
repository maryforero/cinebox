package co.edu.uts.cinebox.servicio;

import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import co.edu.uts.cinebox.dto.PeliculaForm;
import co.edu.uts.cinebox.modelo.Clasificacion;
import co.edu.uts.cinebox.modelo.Genero;
import co.edu.uts.cinebox.modelo.Pelicula;
import co.edu.uts.cinebox.repositorio.ClasificacionRepository;
import co.edu.uts.cinebox.repositorio.GeneroRepository;
import co.edu.uts.cinebox.repositorio.PeliculaRepository;

/** HU-05: registro de películas con sus géneros y póster. */
@Service
public class PeliculaService {

    static final long MAX_POSTER_BYTES = 2L * 1024 * 1024;              // REQ-05.2
    static final Set<String> TIPOS_POSTER = Set.of("image/jpeg", "image/png");

    private final PeliculaRepository peliculas;
    private final GeneroRepository generos;
    private final ClasificacionRepository clasificaciones;
    private final AuditoriaService auditoria;

    public PeliculaService(PeliculaRepository peliculas, GeneroRepository generos,
                           ClasificacionRepository clasificaciones, AuditoriaService auditoria) {
        this.peliculas = peliculas;
        this.generos = generos;
        this.clasificaciones = clasificaciones;
        this.auditoria = auditoria;
    }

    @Transactional(readOnly = true)
    public List<Pelicula> listar() {
        return peliculas.listarConGeneros();
    }

    @Transactional(readOnly = true)
    public List<Pelicula> listarActivas() {
        return peliculas.listarActivas();
    }

    @Transactional(readOnly = true)
    public Pelicula buscar(Integer id) {
        Pelicula p = peliculas.findById(id).orElseThrow(() -> new ReglaNegocioException("La película no existe"));
        p.getGeneros().size();
        return p;
    }

    @Transactional(readOnly = true)
    public List<Genero> generos() {
        return generos.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public List<Clasificacion> clasificaciones() {
        return clasificaciones.findAllByOrderByEdadMinimaAsc();
    }

    @Transactional
    public Pelicula guardar(PeliculaForm form, MultipartFile poster) {
        String titulo = form.getTitulo().trim();
        boolean nueva = form.getId() == null;
        boolean repetida = nueva
                ? peliculas.existsByTituloIgnoreCaseAndAnioEstreno(titulo, form.getAnioEstreno())
                : peliculas.existsByTituloIgnoreCaseAndAnioEstrenoAndIdNot(titulo, form.getAnioEstreno(), form.getId());
        if (repetida) {                                                  // RN-11
            throw new ReglaNegocioException("titulo", "Ya existe una película con ese título y año de estreno");
        }
        Pelicula p = nueva ? new Pelicula() : buscar(form.getId());
        p.setTitulo(titulo);
        p.setAnioEstreno(form.getAnioEstreno());
        p.setSinopsis(form.getSinopsis().trim());
        p.setDuracionMin(form.getDuracionMin());
        p.setClasificacion(clasificaciones.findById(form.getIdClasificacion())
                .orElseThrow(() -> new ReglaNegocioException("idClasificacion", "La clasificación no existe")));
        Set<Genero> elegidos = new HashSet<>(generos.findAllById(form.getIdGeneros()));
        if (elegidos.isEmpty()) {
            throw new ReglaNegocioException("idGeneros", "Selecciona al menos un género");
        }
        p.getGeneros().clear();
        p.getGeneros().addAll(elegidos);
        if (poster != null && !poster.isEmpty()) {
            asignarPoster(p, poster);
        }
        Pelicula guardada = peliculas.save(p);
        auditoria.registrar(nueva ? "CREAR_PELICULA" : "EDITAR_PELICULA", "pelicula", guardada.getId(), titulo);
        return guardada;
    }

    /** RN-12: una película con funciones futuras no se puede desactivar. */
    @Transactional
    public void cambiarEstado(Integer id, boolean activar) {
        Pelicula p = buscar(id);
        if (!activar && peliculas.contarFuncionesFuturas(id) > 0) {
            throw new ReglaNegocioException("No se puede desactivar «" + p.getTitulo() + "» porque tiene funciones programadas");
        }
        p.setEstado(activar ? Pelicula.ACTIVA : Pelicula.INACTIVA);
        auditoria.registrar(activar ? "ACTIVAR_PELICULA" : "DESACTIVAR_PELICULA", "pelicula", id, p.getTitulo());
    }

    private void asignarPoster(Pelicula p, MultipartFile poster) {
        if (!TIPOS_POSTER.contains(poster.getContentType()) || poster.getSize() > MAX_POSTER_BYTES) {
            throw new ReglaNegocioException("poster", "El póster debe ser JPG o PNG de máximo 2 MB");
        }
        try {
            p.setPoster(poster.getBytes());
            p.setPosterTipo(poster.getContentType());
        } catch (IOException e) {
            throw new ReglaNegocioException("poster", "No se pudo leer el póster");
        }
    }
}
