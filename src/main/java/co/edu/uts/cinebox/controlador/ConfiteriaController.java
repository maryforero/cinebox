package co.edu.uts.cinebox.controlador;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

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

import co.edu.uts.cinebox.dto.ProductoForm;
import co.edu.uts.cinebox.modelo.Producto;
import co.edu.uts.cinebox.modelo.VentaConfiteria;
import co.edu.uts.cinebox.servicio.ConfiteriaService;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.UsuarioService;
import jakarta.validation.Valid;

/** HU-14 y HU-15: el Encargado de confitería maneja productos, combos, inventario y ventas. */
@Controller
@RequestMapping("/confiteria")
public class ConfiteriaController {

    private final ConfiteriaService confiteria;
    private final UsuarioService usuarios;

    public ConfiteriaController(ConfiteriaService confiteria, UsuarioService usuarios) {
        this.confiteria = confiteria;
        this.usuarios = usuarios;
    }

    // ---------------- Productos ----------------

    @GetMapping("/productos")
    public String productos(Model model) {
        model.addAttribute("productos", confiteria.productos());
        return "confiteria/productos";
    }

    @GetMapping("/productos/nuevo")
    public String nuevoProducto(Model model) {
        model.addAttribute("form", new ProductoForm());
        return "confiteria/producto-form";
    }

    @GetMapping("/productos/{id}/editar")
    public String editarProducto(@PathVariable Integer id, Model model) {
        Producto p = confiteria.producto(id);
        ProductoForm form = new ProductoForm();
        form.setId(p.getId());
        form.setNombre(p.getNombre());
        form.setPrecio(p.getPrecio());
        form.setStock(p.getStock());
        form.setStockMinimo(p.getStockMinimo());
        model.addAttribute("form", form);
        return "confiteria/producto-form";
    }

    @PostMapping("/productos")
    public String guardarProducto(@Valid @ModelAttribute("form") ProductoForm form, BindingResult errores,
                                  RedirectAttributes flash) {
        if (!errores.hasErrors()) {
            try {
                Producto p = confiteria.guardarProducto(form);
                flash.addFlashAttribute("mensajeExito", "Producto «" + p.getNombre() + "» guardado");
                return "redirect:/confiteria/productos";
            } catch (ReglaNegocioException e) {
                Formularios.rechazar(errores, e);
            }
        }
        return "confiteria/producto-form";
    }

    @PostMapping("/productos/{id}/estado")
    public String estadoProducto(@PathVariable Integer id, @RequestParam boolean activar, RedirectAttributes flash) {
        confiteria.cambiarEstadoProducto(id, activar);
        flash.addFlashAttribute("mensajeExito", activar ? "Producto activado" : "Producto desactivado");
        return "redirect:/confiteria/productos";
    }

    // ---------------- Combos ----------------

    @GetMapping("/combos")
    public String combos(Model model) {
        model.addAttribute("combos", confiteria.combos());
        model.addAttribute("productos", confiteria.productosActivos());
        return "confiteria/combos";
    }

    /** Los campos «p-ID» traen la cantidad de cada producto del combo. */
    @PostMapping("/combos")
    public String crearCombo(@RequestParam String nombre, @RequestParam(required = false) BigDecimal precio,
                             @RequestParam Map<String, String> campos, RedirectAttributes flash) {
        try {
            confiteria.crearCombo(nombre, precio, cantidades(campos, "p-"));
            flash.addFlashAttribute("mensajeExito", "Combo «" + nombre.trim() + "» creado");
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/confiteria/combos";
    }

    // ---------------- Ventas ----------------

    @GetMapping("/venta")
    public String venta(Model model) {
        model.addAttribute("productos", confiteria.productosActivos());
        model.addAttribute("combos", confiteria.combos().stream().filter(c -> c.isActivo()).toList());
        model.addAttribute("ventas", confiteria.ventasRecientes());
        return "confiteria/venta";
    }

    /** Los campos «p-ID» y «c-ID» traen la cantidad de cada producto y combo vendidos. */
    @PostMapping("/venta")
    public String vender(@RequestParam Map<String, String> campos, @RequestParam(required = false) String codigoBoleta,
                         Authentication auth, RedirectAttributes flash) {
        try {
            VentaConfiteria v = confiteria.vender(usuarios.buscarPorCorreo(auth.getName()),
                    cantidades(campos, "p-"), cantidades(campos, "c-"), codigoBoleta);
            flash.addFlashAttribute("mensajeExito", "Venta registrada por $" + String.format("%,d", v.getTotal().longValue()).replace(',', '.'));
            flash.addFlashAttribute("ventaNueva", v.getId());
        } catch (ReglaNegocioException e) {
            flash.addFlashAttribute("mensajeError", e.getMessage());
        }
        return "redirect:/confiteria/venta";
    }

    private static Map<Integer, Integer> cantidades(Map<String, String> campos, String prefijo) {
        Map<Integer, Integer> resultado = new LinkedHashMap<>();
        campos.forEach((clave, valor) -> {
            if (clave.startsWith(prefijo) && valor != null && !valor.isBlank()) {
                try {
                    int cantidad = Integer.parseInt(valor.trim());
                    if (cantidad < 0 || cantidad > 50) {
                        throw new ReglaNegocioException("Las cantidades van de 0 a 50");
                    }
                    resultado.put(Integer.valueOf(clave.substring(prefijo.length())), cantidad);
                } catch (NumberFormatException e) {
                    throw new ReglaNegocioException("Escribe cantidades en números enteros");
                }
            }
        });
        return resultado;
    }
}
