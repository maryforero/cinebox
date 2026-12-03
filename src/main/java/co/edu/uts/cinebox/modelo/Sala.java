package co.edu.uts.cinebox.modelo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "cb_sala")
public class Sala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_sala")
    private Integer id;

    @Column(nullable = false, unique = true, length = 40)
    private String nombre;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_tipo_sala")
    private TipoSala tipo;

    @Column(nullable = false)
    private int filas;

    @Column(nullable = false)
    private int columnas;

    @Column(name = "filas_preferenciales", nullable = false)
    private int filasPreferenciales;

    @Column(nullable = false)
    private boolean activa = true;

    /** Relación uno a muchos: la llave foránea id_sala está en la tabla silla. */
    @OneToMany(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "id_sala", nullable = false)
    @OrderBy("fila, numero")
    private List<Silla> sillas = new ArrayList<>();

    public int getCapacidad() {
        return filas * columnas;
    }

    /** Sillas agrupadas por fila (A, B, C...) para dibujar el mapa. */
    public Map<String, List<Silla>> getMapa() {
        Map<String, List<Silla>> mapa = new LinkedHashMap<>();
        for (Silla s : sillas) {
            mapa.computeIfAbsent(s.getFila(), f -> new ArrayList<>()).add(s);
        }
        return mapa;
    }

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public TipoSala getTipo() { return tipo; }
    public void setTipo(TipoSala tipo) { this.tipo = tipo; }
    public int getFilas() { return filas; }
    public void setFilas(int filas) { this.filas = filas; }
    public int getColumnas() { return columnas; }
    public void setColumnas(int columnas) { this.columnas = columnas; }
    public int getFilasPreferenciales() { return filasPreferenciales; }
    public void setFilasPreferenciales(int filasPreferenciales) { this.filasPreferenciales = filasPreferenciales; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
    public List<Silla> getSillas() { return sillas; }
}
