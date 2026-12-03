package co.edu.uts.cinebox.controlador;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.cinebox.modelo.Reserva;
import co.edu.uts.cinebox.modelo.Usuario;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.ReservaService;
import co.edu.uts.cinebox.servicio.UsuarioService;

/** HU-09 a HU-11: el Cliente reserva sillas, paga, ve sus boletas y cancela. */
@Controller
@RequestMapping("/reservas")
public class ReservaController {

    private final ReservaService reservas;
    private final UsuarioService usuarios;

    public ReservaController(ReservaService reservas, UsuarioService usuarios) {
        this.reservas = reservas;
        this.usuarios = usuarios;
    }

    /** Mapa de sillas de una función. */
    @GetMapping("/funcion/{idFuncion}")
    public String mapa(@PathVariable Integer idFuncion, Model model) {
        model.addAttribute("mapa", reservas.mapa(idFuncion));
        model.addAttribute("accion", "/reservas");
        return "reservas/mapa";
    }

    @PostMapping
    public String reservar(@RequestParam Integer idFuncion, @RequestParam(required = false) List<Integer> sillas,
                           Authentication auth, RedirectAttributes flash) {
        try {
            Reserva r = reservas.reservar(cliente(auth), idFuncion, sillas);
            return "redirect:/reservas/" + r.getId() + "/pago";
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
            return "redirect:/reservas/funcion/" + idFuncion;
        }
    }

    @GetMapping("/mias")
    public String mias(Authentication auth, Model model) {
        List<Reserva> lista = reservas.deCliente(cliente(auth));
        model.addAttribute("reservas", lista);
        model.addAttribute("servicio", reservas);
        return "reservas/mias";
    }

    @GetMapping("/{id}/pago")
    public String pago(@PathVariable Integer id, Authentication auth, Model model) {
        Reserva r = reservas.propia(id, cliente(auth));
        if (!r.isPendiente()) {
            return "redirect:/reservas/" + id;
        }
        model.addAttribute("reserva", r);
        return "reservas/pago";
    }

    @PostMapping("/{id}/pago")
    public String pagar(@PathVariable Integer id, @RequestParam String medio, Authentication auth,
                        RedirectAttributes flash) {
        try {
            boolean correo = reservas.pagar(id, cliente(auth), medio);
            flash.addFlashAttribute("mensajeExito", correo
                    ? "¡Pago aprobado! Te enviamos las boletas a tu correo."
                    : "¡Pago aprobado! Aquí están tus boletas con su código QR.");
            return "redirect:/reservas/" + id;
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
            return "redirect:/reservas/mias";
        }
    }

    /** Boletas de una reserva con su código QR. */
    @GetMapping("/{id}")
    public String detalle(@PathVariable Integer id, Authentication auth, Model model) {
        Reserva r = reservas.propia(id, cliente(auth));
        model.addAttribute("reserva", r);
        model.addAttribute("puedeCancelar", reservas.sePuedeCancelar(r));
        return "reservas/detalle";
    }

    @PostMapping("/{id}/cancelar")
    public String cancelar(@PathVariable Integer id, Authentication auth, RedirectAttributes flash) {
        try {
            reservas.cancelar(id, cliente(auth));
            flash.addFlashAttribute("mensajeExito", "Reserva cancelada; las sillas quedaron libres de nuevo");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/reservas/mias";
    }

    private Usuario cliente(Authentication auth) {
        return usuarios.buscarPorCorreo(auth.getName());
    }
}
