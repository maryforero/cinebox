package co.edu.uts.cinebox.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

/** Reserva o compra de una o varias sillas de una función (HU-09 a HU-12). */
@Entity
@Table(name = "cb_reserva")
public class Reserva {

    public static final String PENDIENTE = "PENDIENTE";
    public static final String PAGADA = "PAGADA";
    public static final String CANCELADA = "CANCELADA";
    public static final String VENCIDA = "VENCIDA";

    public static final String CANAL_WEB = "WEB";
    public static final String CANAL_TAQUILLA = "TAQUILLA";
    public static final String CANAL_API = "API";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_reserva")
    private Integer id;

    @Column(nullable = false, unique = true, length = 12)
    private String codigo;

    /** Cliente dueño de la reserva; es null en las ventas de taquilla. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_usuario")
    private Usuario usuario;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_funcion")
    private Funcion funcion;

    @Column(nullable = false, length = 15)
    private String estado;

    @Column(nullable = false, length = 10)
    private String canal;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal total;

    @Column(name = "fecha_creacion", nullable = false)
    private LocalDateTime fechaCreacion = LocalDateTime.now();

    @Column(name = "vence_en")
    private LocalDateTime venceEn;

    /** Relación uno a muchos: las boletas tienen la llave foránea id_reserva. */
    @OneToMany(mappedBy = "reserva", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<Boleta> boletas = new ArrayList<>();

    public boolean isPendiente() { return PENDIENTE.equals(estado); }
    public boolean isPagada() { return PAGADA.equals(estado); }

    /** Segundos que le quedan a una reserva pendiente antes de vencer (REQ-09.4). */
    public long getSegundosRestantes() {
        if (!isPendiente() || venceEn == null) {
            return 0;
        }
        return Math.max(0, java.time.Duration.between(LocalDateTime.now(), venceEn).getSeconds());
    }

    public String getSillasTexto() {
        return String.join(", ", boletas.stream().map(b -> b.getSilla().getEtiqueta()).toList());
    }

    public Integer getId() { return id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public Usuario getUsuario() { return usuario; }
    public void setUsuario(Usuario usuario) { this.usuario = usuario; }
    public Funcion getFuncion() { return funcion; }
    public void setFuncion(Funcion funcion) { this.funcion = funcion; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
    public String getCanal() { return canal; }
    public void setCanal(String canal) { this.canal = canal; }
    public BigDecimal getTotal() { return total; }
    public void setTotal(BigDecimal total) { this.total = total; }
    public LocalDateTime getFechaCreacion() { return fechaCreacion; }
    public LocalDateTime getVenceEn() { return venceEn; }
    public void setVenceEn(LocalDateTime venceEn) { this.venceEn = venceEn; }
    public List<Boleta> getBoletas() { return boletas; }
}
