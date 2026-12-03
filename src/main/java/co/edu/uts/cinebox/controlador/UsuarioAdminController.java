package co.edu.uts.cinebox.controlador;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.cinebox.dto.UsuarioForm;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.UsuarioService;
import jakarta.validation.Valid;

/** HU-03: el Administrador crea usuarios, les asigna un rol y los activa o desactiva. */
@Controller
@RequestMapping("/admin/usuarios")
public class UsuarioAdminController {

    private final UsuarioService usuarios;

    public UsuarioAdminController(UsuarioService usuarios) {
        this.usuarios = usuarios;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) Integer rol,
                         @RequestParam(required = false) Boolean activo,
                         @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("pagina", usuarios.listar(rol, activo, pagina));
        model.addAttribute("roles", usuarios.roles());
        model.addAttribute("rolFiltro", rol);
        model.addAttribute("activoFiltro", activo);
        return "admin/usuarios";
    }

    @GetMapping("/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("form", new UsuarioForm());
        model.addAttribute("roles", usuarios.roles());
        return "admin/usuario-form";
    }

    @PostMapping
    public String crear(@Valid @ModelAttribute("form") UsuarioForm form, BindingResult errores,
                        Model model, RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                usuarios.crearUsuario(form);
                flash.addFlashAttribute("mensajeExito", "Usuario " + form.getCorreo() + " creado");
                return "redirect:/admin/usuarios";
            } catch (ReglaNegocioException e) {
                Formularios.rechazar(errores, e);
            }
        }
        model.addAttribute("roles", usuarios.roles());
        return "admin/usuario-form";
    }

    @PostMapping("/{id}/estado")
    public String cambiarEstado(@PathVariable Integer id, @RequestParam boolean activar,
                                Authentication auth, RedirectAttributes flash) {
        try {
            usuarios.cambiarEstado(id, activar, auth.getName());
            flash.addFlashAttribute("mensajeExito", activar ? "Usuario activado" : "Usuario desactivado");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/admin/usuarios";
    }
}
