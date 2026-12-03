package co.edu.uts.cinebox.controlador;

import java.util.Map;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.cinebox.dto.RegistroForm;
import co.edu.uts.cinebox.modelo.Usuario;
import co.edu.uts.cinebox.servicio.AuditoriaService;
import co.edu.uts.cinebox.servicio.PeliculaService;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.UsuarioService;
import jakarta.validation.Valid;

/** Página de inicio, inicio de sesión (HU-01), registro (HU-02) y panel por rol (HU-04). */
@Controller
public class InicioController {

    /** Ruta del panel de cada rol (REQ-01.1). */
    private static final Map<String, String> PANEL_POR_ROL = Map.of(
            "ADMINISTRADOR", "admin",
            "PROGRAMADOR", "cartelera",
            "TAQUILLERO", "taquilla",
            "CONFITERIA", "confiteria",
            "GERENTE", "gerencia",
            "CLIENTE", "cliente");

    private static final Map<String, String> MENSAJES_LOGIN = Map.of(
            "credenciales", "Correo o contraseña incorrectos",
            "bloqueada", "Cuenta bloqueada por 15 minutos por demasiados intentos fallidos",
            "inactiva", "La cuenta está desactivada");

    private final UsuarioService usuarios;
    private final PeliculaService peliculas;
    private final AuditoriaService auditoria;
    private final co.edu.uts.cinebox.servicio.FuncionService funciones;

    public InicioController(UsuarioService usuarios, PeliculaService peliculas, AuditoriaService auditoria,
                            co.edu.uts.cinebox.servicio.FuncionService funciones) {
        this.usuarios = usuarios;
        this.peliculas = peliculas;
        this.auditoria = auditoria;
        this.funciones = funciones;
    }

    /** HU-08: cartelera pública por fecha, con filtro opcional por género. */
    @GetMapping("/")
    public String inicio(@RequestParam(required = false) @org.springframework.format.annotation.DateTimeFormat(
                                 iso = org.springframework.format.annotation.DateTimeFormat.ISO.DATE) java.time.LocalDate fecha,
                         @RequestParam(required = false) Integer genero, Model model) {
        java.util.List<java.time.LocalDate> dias = funciones.diasCartelera();
        if (fecha == null || !dias.contains(fecha)) {
            fecha = dias.get(0);
        }
        model.addAttribute("dias", dias);
        model.addAttribute("fecha", fecha);
        model.addAttribute("genero", genero);
        model.addAttribute("generos", peliculas.generos());
        model.addAttribute("cartelera", funciones.cartelera(fecha, genero));
        return "inicio";
    }

    @GetMapping("/login")
    public String login(@RequestParam(required = false) String error, Model model,
                        @Value("${cinebox.acceso-rapido:false}") boolean accesoRapido,
                        @Value("${cinebox.acceso-rapido.clave:}") String claveDemo) {
        model.addAttribute("accesoRapido", accesoRapido);
        model.addAttribute("claveDemo", claveDemo);
        if (error != null) {
            model.addAttribute("mensajeError", MENSAJES_LOGIN.getOrDefault(error, MENSAJES_LOGIN.get("credenciales")));
        }
        return "login";
    }

    @GetMapping("/registro")
    public String registro(Model model) {
        model.addAttribute("form", new RegistroForm());
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@Valid @ModelAttribute("form") RegistroForm form, BindingResult errores,
                            RedirectAttributes flash) {
        if (errores.hasErrors()) {
            return "registro";
        }
        try {
            usuarios.registrarCliente(form);
        } catch (ReglaNegocioException e) {
            Formularios.rechazar(errores, e);
            return "registro";
        }
        flash.addFlashAttribute("mensajeExito", "Cuenta creada, ya puedes iniciar sesión");
        return "redirect:/login";
    }

    /** Ruta del panel del rol que tiene la sesión (las autoridades vienen como ROLE_X). */
    public static String rutaPanel(Authentication auth) {
        return auth.getAuthorities().stream()
                .map(a -> PANEL_POR_ROL.get(a.getAuthority().replace("ROLE_", "")))
                .filter(java.util.Objects::nonNull)
                .findFirst()
                .map(seccion -> "/panel/" + seccion)
                .orElse("/");
    }

    @GetMapping("/panel")
    public String panel(Authentication auth) {
        return "redirect:" + rutaPanel(auth);
    }

    @GetMapping("/panel/{seccion}")
    public String panelRol(@PathVariable String seccion, Authentication auth, Model model) {
        Usuario u = usuarios.buscarPorCorreo(auth.getName());
        model.addAttribute("usuario", u);
        if ("ADMINISTRADOR".equals(u.getRol().getNombre())) {
            model.addAttribute("auditorias", auditoria.ultimas());
        }
        return "panel/panel";
    }

    /** HU-17: aplicación móvil que consume la API GraphQL. */
    @GetMapping("/movil")
    public String movil() {
        return "redirect:/movil/index.html";
    }

    @GetMapping("/403")
    public String prohibido() {
        return "error/403";
    }
}
