package co.edu.uts.cinebox.controlador;

import java.util.stream.Collectors;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.cinebox.dto.PeliculaForm;
import co.edu.uts.cinebox.modelo.Genero;
import co.edu.uts.cinebox.modelo.Pelicula;
import co.edu.uts.cinebox.servicio.PeliculaService;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import jakarta.validation.Valid;

/** HU-05: el Programador de cartelera registra películas con sus géneros. */
@Controller
public class PeliculaController {

    private final PeliculaService peliculas;

    public PeliculaController(PeliculaService peliculas) {
        this.peliculas = peliculas;
    }

    @GetMapping("/cartelera/peliculas")
    public String listar(Model model) {
        model.addAttribute("peliculas", peliculas.listar());
        return "cartelera/peliculas";
    }

    @GetMapping("/cartelera/peliculas/nueva")
    public String nueva(Model model) {
        return formulario(new PeliculaForm(), model);
    }

    @GetMapping("/cartelera/peliculas/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Pelicula p = peliculas.buscar(id);
        PeliculaForm form = new PeliculaForm();
        form.setId(p.getId());
        form.setTitulo(p.getTitulo());
        form.setAnioEstreno(p.getAnioEstreno());
        form.setSinopsis(p.getSinopsis());
        form.setDuracionMin(p.getDuracionMin());
        form.setIdClasificacion(p.getClasificacion().getId());
        form.setIdGeneros(p.getGeneros().stream().map(Genero::getId).collect(Collectors.toList()));
        model.addAttribute("tienePoster", p.tienePoster());
        return formulario(form, model);
    }

    @PostMapping("/cartelera/peliculas")
    public String guardar(@Valid @ModelAttribute("form") PeliculaForm form, BindingResult errores,
                          @RequestParam(required = false) MultipartFile poster,
                          Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                Pelicula p = peliculas.guardar(form, poster);
                flash.addFlashAttribute("mensajeExito", "Película «" + p.getTitulo() + "» guardada");
                return "redirect:/cartelera/peliculas";
            } catch (ReglaNegocioException e) {
                if ("poster".equals(e.getCampo())) {
                    model.addAttribute("errorPoster", e.getMessage());
                } else {
                    Formularios.rechazar(errores, e);
                }
            }
        }
        return formulario(form, model);
    }

    @PostMapping("/cartelera/peliculas/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam boolean activar, RedirectAttributes flash) {
        try {
            peliculas.cambiarEstado(id, activar);
            flash.addFlashAttribute("mensajeExito", activar ? "Película activada" : "Película desactivada");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/cartelera/peliculas";
    }

    /** Imagen del póster guardada en la base de datos. */
    @GetMapping("/peliculas/{id}/poster")
    public ResponseEntity<byte[]> poster(@PathVariable Integer id) {
        Pelicula p = peliculas.buscar(id);
        if (!p.tienePoster()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(p.getPosterTipo()))
                .cacheControl(CacheControl.noCache())
                .body(p.getPoster());
    }

    private String formulario(PeliculaForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("generos", peliculas.generos());
        model.addAttribute("clasificaciones", peliculas.clasificaciones());
        return "cartelera/pelicula-form";
    }
}
