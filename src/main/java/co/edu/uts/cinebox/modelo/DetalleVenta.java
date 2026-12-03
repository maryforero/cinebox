package co.edu.uts.cinebox.modelo;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Línea de una venta de confitería: un producto o un combo con su cantidad. */
@Entity
@Table(name = "cb_detalle_venta")
public class DetalleVenta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_detalle")
    private Integer id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_venta")
    private VentaConfiteria venta;

    @ManyToOne
    @JoinColumn(name = "id_producto")
    private Producto producto;

    @ManyToOne
    @JoinColumn(name = "id_combo")
    private Combo combo;

    @Column(nullable = false)
    private int cantidad;

    @Column(name = "precio_unitario", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioUnitario;

    protected DetalleVenta() {
    }

    public DetalleVenta(VentaConfiteria venta, Producto producto, Combo combo, int cantidad) {
        this.venta = venta;
        this.producto = producto;
        this.combo = combo;
        this.cantidad = cantidad;
        this.precioUnitario = producto != null ? producto.getPrecio() : combo.getPrecio();
    }

    public BigDecimal getSubtotal() {
        return precioUnitario.multiply(BigDecimal.valueOf(cantidad));
    }

    public String getDescripcion() {
        return producto != null ? producto.getNombre() : combo.getNombre();
    }

    public Integer getId() { return id; }
    public Producto getProducto() { return producto; }
    public Combo getCombo() { return combo; }
    public int getCantidad() { return cantidad; }
    public BigDecimal getPrecioUnitario() { return precioUnitario; }
}
