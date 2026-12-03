package co.edu.uts.cinebox.controlador;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import co.edu.uts.cinebox.servicio.AuditoriaService;

/** HU-18: el Administrador consulta y filtra la auditoría. No hay opciones para editarla ni borrarla (RN-48). */
@Controller
public class AuditoriaController {

    private final AuditoriaService auditoria;

    public AuditoriaController(AuditoriaService auditoria) {
        this.auditoria = auditoria;
    }

    @GetMapping("/admin/auditoria")
    public String listar(@RequestParam(required = false) String usuario,
                         @RequestParam(required = false) String accion,
                         @RequestParam(required = false) String entidad,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                         @RequestParam(defaultValue = "0") int pagina, Model model) {
        model.addAttribute("pagina", auditoria.buscar(usuario, accion, entidad, desde, hasta, pagina));
        model.addAttribute("acciones", auditoria.acciones());
        model.addAttribute("entidades", auditoria.entidades());
        model.addAttribute("usuario", usuario);
        model.addAttribute("accion", accion);
        model.addAttribute("entidad", entidad);
        model.addAttribute("desde", desde);
        model.addAttribute("hasta", hasta);
        return "admin/auditoria";
    }
}
