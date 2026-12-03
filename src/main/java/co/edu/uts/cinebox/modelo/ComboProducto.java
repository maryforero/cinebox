package co.edu.uts.cinebox.modelo;

import java.io.Serializable;
import java.util.Objects;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;

/** Entidad intermedia de la relación muchos a muchos Combo ↔ Producto, con la cantidad de cada producto. */
@Entity
@Table(name = "cb_combo_producto")
public class ComboProducto {

    @EmbeddedId
    private Llave id = new Llave();

    @ManyToOne
    @MapsId("idCombo")
    @JoinColumn(name = "id_combo")
    private Combo combo;

    @ManyToOne
    @MapsId("idProducto")
    @JoinColumn(name = "id_producto")
    private Producto producto;

    @Column(nullable = false)
    private int cantidad;

    protected ComboProducto() {
    }

    public ComboProducto(Combo combo, Producto producto, int cantidad) {
        this.combo = combo;
        this.producto = producto;
        this.cantidad = cantidad;
    }

    public Combo getCombo() { return combo; }
    public Producto getProducto() { return producto; }
    public int getCantidad() { return cantidad; }

    @Embeddable
    public static class Llave implements Serializable {
        @Column(name = "id_combo")
        private Integer idCombo;
        @Column(name = "id_producto")
        private Integer idProducto;

        @Override
        public boolean equals(Object o) {
            return o instanceof Llave l && Objects.equals(idCombo, l.idCombo) && Objects.equals(idProducto, l.idProducto);
        }

        @Override
        public int hashCode() {
            return Objects.hash(idCombo, idProducto);
        }
    }
}
