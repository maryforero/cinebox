package co.edu.uts.cinebox.controlador;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.cinebox.dto.SalaForm;
import co.edu.uts.cinebox.modelo.Sala;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.SalaService;
import jakarta.validation.Valid;

/**
 * HU-06: el Administrador registra salas (/admin/salas).
 * Programador, Taquillero y Gerente solo consultan las salas y su mapa (/salas).
 */
@Controller
public class SalaController {

    private final SalaService salas;

    public SalaController(SalaService salas) {
        this.salas = salas;
    }

    @GetMapping({"/admin/salas", "/salas"})
    public String listar(Model model) {
        model.addAttribute("salas", salas.listar());
        return "admin/salas";
    }

    @GetMapping({"/admin/salas/{id}", "/salas/{id}"})
    public String mapa(@PathVariable Integer id, Model model) {
        model.addAttribute("sala", salas.buscarConSillas(id));
        return "admin/sala-mapa";
    }

    @GetMapping("/admin/salas/nueva")
    public String nueva(Model model) {
        return formulario(new SalaForm(), model);
    }

    @GetMapping("/admin/salas/{id}/editar")
    public String editar(@PathVariable Integer id, Model model) {
        Sala s = salas.buscarConSillas(id);
        SalaForm form = new SalaForm();
        form.setId(s.getId());
        form.setNombre(s.getNombre());
        form.setIdTipo(s.getTipo().getId());
        form.setFilas(s.getFilas());
        form.setColumnas(s.getColumnas());
        form.setFilasPreferenciales(s.getFilasPreferenciales());
        form.setActiva(s.isActiva());
        return formulario(form, model);
    }

    @PostMapping("/admin/salas")
    public String guardar(@Valid @ModelAttribute("form") SalaForm form, BindingResult errores,
                          Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                Sala s = salas.guardar(form);
                flash.addFlashAttribute("mensajeExito",
                        "Sala «" + s.getNombre() + "» guardada con " + s.getCapacidad() + " sillas");
                return "redirect:/admin/salas/" + s.getId();
            } catch (ReglaNegocioException e) {
                Formularios.rechazar(errores, e);
            }
        }
        return formulario(form, model);
    }

    private String formulario(SalaForm form, Model model) {
        model.addAttribute("form", form);
        model.addAttribute("tipos", salas.tipos());
        return "admin/sala-form";
    }
}
