package co.edu.uts.cinebox.servicio;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.cinebox.dto.ProductoForm;
import co.edu.uts.cinebox.modelo.Boleta;
import co.edu.uts.cinebox.modelo.Combo;
import co.edu.uts.cinebox.modelo.ComboProducto;
import co.edu.uts.cinebox.modelo.DetalleVenta;
import co.edu.uts.cinebox.modelo.Producto;
import co.edu.uts.cinebox.modelo.Usuario;
import co.edu.uts.cinebox.modelo.VentaConfiteria;
import co.edu.uts.cinebox.repositorio.BoletaRepository;
import co.edu.uts.cinebox.repositorio.ComboRepository;
import co.edu.uts.cinebox.repositorio.ProductoRepository;
import co.edu.uts.cinebox.repositorio.VentaConfiteriaRepository;

/** HU-14 (productos, combos e inventario) y HU-15 (ventas de confitería). */
@Service
public class ConfiteriaService {

    private final ProductoRepository productos;
    private final ComboRepository combos;
    private final VentaConfiteriaRepository ventas;
    private final BoletaRepository boletas;
    private final AuditoriaService auditoria;

    public ConfiteriaService(ProductoRepository productos, ComboRepository combos, VentaConfiteriaRepository ventas,
                             BoletaRepository boletas, AuditoriaService auditoria) {
        this.productos = productos;
        this.combos = combos;
        this.ventas = ventas;
        this.boletas = boletas;
        this.auditoria = auditoria;
    }

    // -----------------------------------------------------------------
    // HU-14: productos y combos
    // -----------------------------------------------------------------

    @Transactional(readOnly = true)
    public List<Producto> productos() {
        return productos.findAllByOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public List<Producto> productosActivos() {
        return productos.findByActivoTrueOrderByNombreAsc();
    }

    @Transactional(readOnly = true)
    public Producto producto(Integer id) {
        return productos.findById(id).orElseThrow(() -> new ReglaNegocioException("El producto no existe"));
    }

    @Transactional
    public Producto guardarProducto(ProductoForm form) {
        String nombre = form.getNombre().trim();
        boolean nuevo = form.getId() == null;
        if (nuevo ? productos.existsByNombreIgnoreCase(nombre) : productos.existsByNombreIgnoreCaseAndIdNot(nombre, form.getId())) {
            throw new ReglaNegocioException("nombre", "Ya existe un producto con ese nombre");
        }
        Producto p = nuevo ? new Producto() : producto(form.getId());
        p.setNombre(nombre);
        p.setPrecio(form.getPrecio());
        p.setStock(form.getStock());
        p.setStockMinimo(form.getStockMinimo());
        Producto guardado = productos.save(p);
        auditoria.registrar(nuevo ? "CREAR_PRODUCTO" : "EDITAR_PRODUCTO", "producto", guardado.getId(),
                nombre + " · stock " + p.getStock());
        return guardado;
    }

    @Transactional
    public void cambiarEstadoProducto(Integer id, boolean activo) {
        Producto p = producto(id);
        p.setActivo(activo);
        auditoria.registrar(activo ? "ACTIVAR_PRODUCTO" : "DESACTIVAR_PRODUCTO", "producto", id, p.getNombre());
    }

    @Transactional(readOnly = true)
    public List<Combo> combos() {
        return combos.listarConProductos();
    }

    /** RN-38: el combo debe costar menos que sus productos por separado. */
    @Transactional
    public Combo crearCombo(String nombre, BigDecimal precio, Map<Integer, Integer> cantidades) {
        if (nombre == null || nombre.isBlank()) {
            throw new ReglaNegocioException("El nombre del combo es obligatorio");
        }
        if (combos.existsByNombreIgnoreCase(nombre.trim())) {
            throw new ReglaNegocioException("Ya existe un combo con ese nombre");
        }
        if (precio == null || precio.signum() <= 0) {
            throw new ReglaNegocioException("El precio del combo es obligatorio");
        }
        Combo c = new Combo();
        c.setNombre(nombre.trim());
        c.setPrecio(precio);
        cantidades.forEach((idProducto, cantidad) -> {
            if (cantidad != null && cantidad > 0) {
                c.getProductos().add(new ComboProducto(c, producto(idProducto), cantidad));
            }
        });
        if (c.getProductos().isEmpty()) {
            throw new ReglaNegocioException("Agrega al menos un producto al combo");
        }
        if (precio.compareTo(c.getPrecioSeparado()) >= 0) {
            throw new ReglaNegocioException("El precio del combo ($" + precio.toBigInteger() + ") debe ser menor que la suma de sus productos ($"
                    + c.getPrecioSeparado().toBigInteger() + ")");
        }
        Combo guardado = combos.save(c);
        auditoria.registrar("CREAR_COMBO", "combo", guardado.getId(), c.getNombre() + ": " + c.getContenido());
        return guardado;
    }

    // -----------------------------------------------------------------
    // HU-15: ventas
    // -----------------------------------------------------------------

    /**
     * RN-40 y RN-41: descuenta el stock de cada producto (en un combo, el de cada componente)
     * y rechaza la venta completa si algún producto no alcanza.
     */
    @Transactional
    public VentaConfiteria vender(Usuario vendedor, Map<Integer, Integer> cantProductos, Map<Integer, Integer> cantCombos,
                                  String codigoBoleta) {
        VentaConfiteria v = new VentaConfiteria();
        v.setVendedor(vendedor);
        if (codigoBoleta != null && !codigoBoleta.isBlank()) {
            Boleta b = boletas.buscarPorCodigo(codigoBoleta.trim())
                    .orElseThrow(() -> new ReglaNegocioException("No existe una boleta con ese código"));
            v.setBoleta(b);
        }
        Map<Producto, Integer> requerido = new LinkedHashMap<>();
        cantProductos.forEach((id, cant) -> {
            if (cant != null && cant > 0) {
                Producto p = producto(id);
                v.agregar(new DetalleVenta(v, p, null, cant));
                requerido.merge(p, cant, Integer::sum);
            }
        });
        Map<Integer, Combo> todosCombos = new LinkedHashMap<>();
        combos.listarConProductos().forEach(c -> todosCombos.put(c.getId(), c));
        cantCombos.forEach((id, cant) -> {
            if (cant != null && cant > 0) {
                Combo c = todosCombos.get(id);
                if (c == null || !c.isActivo()) {
                    throw new ReglaNegocioException("El combo no está disponible");
                }
                v.agregar(new DetalleVenta(v, null, c, cant));
                for (ComboProducto cp : c.getProductos()) {
                    requerido.merge(producto(cp.getProducto().getId()), cp.getCantidad() * cant, Integer::sum);
                }
            }
        });
        if (v.getDetalles().isEmpty()) {
            throw new ReglaNegocioException("Agrega al menos un producto o combo");
        }
        requerido.forEach((p, cant) -> {                                             // REQ-15.2
            if (!p.isActivo()) {
                throw new ReglaNegocioException("«" + p.getNombre() + "» no está disponible");
            }
            if (p.getStock() < cant) {
                throw new ReglaNegocioException("No hay stock suficiente de «" + p.getNombre() + "»: se necesitan "
                        + cant + " y quedan " + p.getStock());
            }
        });
        requerido.forEach((p, cant) -> p.setStock(p.getStock() - cant));            // REQ-15.1
        VentaConfiteria guardada = ventas.save(v);
        auditoria.registrarPara(vendedor, "VENTA_CONFITERIA", "venta_confiteria", guardada.getId(),
                "$" + v.getTotal().toBigInteger() + (v.getBoleta() != null ? " · boleta " + v.getBoleta().getSilla().getEtiqueta() : ""));
        return guardada;
    }

    @Transactional(readOnly = true)
    public List<VentaConfiteria> ventasRecientes() {
        List<Integer> ids = ventas.idsRecientes(PageRequest.of(0, 10));
        return ids.isEmpty() ? List.of() : ventas.conDetalles(ids);
    }

    @Transactional(readOnly = true)
    public VentaConfiteria venta(Integer id) {
        return ventas.buscarCompleta(id).orElseThrow(() -> new ReglaNegocioException("La venta no existe"));
    }
}
