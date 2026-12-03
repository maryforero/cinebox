package co.edu.uts.cinebox.controlador;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import co.edu.uts.cinebox.modelo.Reserva;
import co.edu.uts.cinebox.servicio.FuncionService;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.ReservaService;

/** HU-12: el Taquillero vende boletas en el mostrador y cobra reservas pendientes. */
@Controller
@RequestMapping("/taquilla")
public class TaquillaController {

    private final ReservaService reservas;
    private final FuncionService funciones;
    private final co.edu.uts.cinebox.servicio.IngresoService ingresos;

    public TaquillaController(ReservaService reservas, FuncionService funciones,
                              co.edu.uts.cinebox.servicio.IngresoService ingresos) {
        this.reservas = reservas;
        this.funciones = funciones;
        this.ingresos = ingresos;
    }

    /** Funciones de hoy y mañana que todavía se pueden vender (RN-34: hasta 10 minutos después de empezar). */
    @GetMapping("/venta")
    public String funciones(Model model) {
        LocalDateTime limite = LocalDateTime.now().minusMinutes(10);
        model.addAttribute("funciones", funciones.listarDesde(LocalDate.now()).stream()
                .filter(f -> f.isProgramada() && f.getInicio().isAfter(limite)
                        && !f.getFecha().isAfter(LocalDate.now().plusDays(1)))
                .toList());
        return "taquilla/funciones";
    }

    @GetMapping("/venta/{idFuncion}")
    public String mapa(@PathVariable Integer idFuncion, Model model) {
        model.addAttribute("mapa", reservas.mapa(idFuncion));
        model.addAttribute("accion", "/taquilla/venta");
        model.addAttribute("taquilla", true);
        return "reservas/mapa";
    }

    @PostMapping("/venta")
    public String vender(@RequestParam Integer idFuncion, @RequestParam(required = false) List<Integer> sillas,
                         @RequestParam String medio, @RequestParam(required = false) BigDecimal recibido,
                         RedirectAttributes flash) {
        try {
            Reserva r = reservas.venderEnTaquilla(idFuncion, sillas, medio, recibido);
            mensajeCambio(flash, medio, recibido, r);
            return "redirect:/taquilla/boletas/" + r.getId();
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
            return "redirect:/taquilla/venta/" + idFuncion;
        }
    }

    /** Buscar una reserva en línea por su código para cobrarla. */
    @GetMapping("/reservas")
    public String buscar(@RequestParam(required = false) String codigo, Model model) {
        if (codigo != null && !codigo.isBlank()) {
            try {
                model.addAttribute("reserva", reservas.buscarPorCodigo(codigo));
            } catch (ReglaNegocioException e) {
                model.addAttribute("mensajeError", e.getMessage());
            }
        }
        model.addAttribute("codigo", codigo);
        return "taquilla/reservas";
    }

    @PostMapping("/reservas/{id}/cobrar")
    public String cobrar(@PathVariable Integer id, @RequestParam String medio,
                         @RequestParam(required = false) BigDecimal recibido, RedirectAttributes flash) {
        try {
            Reserva r = reservas.cobrarEnTaquilla(id, medio, recibido);
            mensajeCambio(flash, medio, recibido, r);
            return "redirect:/taquilla/boletas/" + r.getId();
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
            return "redirect:/taquilla/reservas";
        }
    }

    /** HU-13: validar el ingreso con el código QR (cámara del celular o código escrito). */
    @GetMapping("/ingreso")
    public String ingreso() {
        return "taquilla/ingreso";
    }

    @PostMapping("/ingreso")
    public String validarIngreso(@RequestParam(required = false) String codigo, Model model) {
        model.addAttribute("resultado", ingresos.validar(codigo));
        return "taquilla/ingreso";
    }

    /** Boletas para imprimir. */
    @GetMapping("/boletas/{idReserva}")
    public String boletas(@PathVariable Integer idReserva, Model model) {
        model.addAttribute("reserva", reservas.buscar(idReserva));
        model.addAttribute("taquilla", true);
        return "reservas/detalle";
    }

    /** RN-33: en efectivo se calcula el cambio. */
    private void mensajeCambio(RedirectAttributes flash, String medio, BigDecimal recibido, Reserva r) {
        String texto = "Venta registrada: " + r.getBoletas().size() + " boleta(s) por $" + String.format("%,d", r.getTotal().longValue()).replace(',', '.');
        if ("EFECTIVO".equals(medio) && recibido != null) {
            texto += ". Cambio: $" + String.format("%,d", recibido.subtract(r.getTotal()).longValue()).replace(',', '.');
        }
        flash.addFlashAttribute("mensajeExito", texto);
    }
}
