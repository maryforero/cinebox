package co.edu.uts.cinebox.modelo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;

/**
 * Combo de confitería (HU-14). Su relación muchos a muchos con Producto se modela con la
 * entidad intermedia ComboProducto, porque la tabla cb_combo_producto guarda también la cantidad.
 */
@Entity
@Table(name = "cb_combo")
public class Combo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_combo")
    private Integer id;

    @Column(nullable = false, unique = true, length = 60)
    private String nombre;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @Column(nullable = false)
    private boolean activo = true;

    @OneToMany(mappedBy = "combo", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<ComboProducto> productos = new ArrayList<>();

    /** Lo que costarían los productos comprados por separado (RN-38). */
    public BigDecimal getPrecioSeparado() {
        return productos.stream()
                .map(cp -> cp.getProducto().getPrecio().multiply(BigDecimal.valueOf(cp.getCantidad())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getAhorro() {
        return getPrecioSeparado().subtract(precio);
    }

    public String getContenido() {
        return String.join(" + ", productos.stream()
                .map(cp -> (cp.getCantidad() > 1 ? cp.getCantidad() + " " : "") + cp.getProducto().getNombre()).toList());
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public BigDecimal getPrecio() { return precio; }
    public void setPrecio(BigDecimal precio) { this.precio = precio; }
    public boolean isActivo() { return activo; }
    public void setActivo(boolean activo) { this.activo = activo; }
    public List<ComboProducto> getProductos() { return productos; }
}
