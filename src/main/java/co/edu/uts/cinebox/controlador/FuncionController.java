package co.edu.uts.cinebox.controlador;

import java.time.LocalDate;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.cinebox.dto.FuncionForm;
import co.edu.uts.cinebox.modelo.Funcion;
import co.edu.uts.cinebox.servicio.FuncionService;
import co.edu.uts.cinebox.servicio.PeliculaService;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.SalaService;
import jakarta.validation.Valid;

/** HU-07: el Programador de cartelera programa funciones sin cruces de horario. */
@Controller
@RequestMapping("/cartelera/funciones")
public class FuncionController {

    private final FuncionService funciones;
    private final PeliculaService peliculas;
    private final SalaService salas;

    public FuncionController(FuncionService funciones, PeliculaService peliculas, SalaService salas) {
        this.funciones = funciones;
        this.peliculas = peliculas;
        this.salas = salas;
    }

    @GetMapping
    public String listar(Model model) {
        model.addAttribute("funciones", funciones.listarDesde(LocalDate.now()));
        return "cartelera/funciones";
    }

    @GetMapping("/nueva")
    public String nueva(Model model) {
        FuncionForm form = new FuncionForm();
        form.setFecha(LocalDate.now().plusDays(1));
        return formulario(form, model);
    }

    @PostMapping
    public String guardar(@Valid @ModelAttribute("form") FuncionForm form, BindingResult errores,
                          Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                Funcion f = funciones.programar(form);
                flash.addFlashAttribute("mensajeExito", "Función de «" + f.getPelicula().getTitulo() + "» programada en "
                        + f.getSala().getNombre());
                return "redirect:/cartelera/funciones";
            } catch (ReglaNegocioException e) {
                Formularios.rechazar(errores, e);
            }
        }
        return formulario(form, model);
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Integer id, RedirectAttributes flash) {
        try {
            funciones.cancelar(id);
            flash.addFlashAttribute("mensajeExito", "Función cancelada");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/cartelera/funciones";
    }

    private String formulario(FuncionForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("peliculas", peliculas.listarActivas());
        model.addAttribute("salas", salas.listar().stream().filter(s -> s.isActiva()).toList());
        return "cartelera/funcion-form";
    }
}
