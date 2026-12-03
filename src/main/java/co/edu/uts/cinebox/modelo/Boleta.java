package co.edu.uts.cinebox.modelo;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Boleta: una silla de una función. Su código único se convierte en QR (HU-10). */
@Entity
@Table(name = "cb_boleta")
public class Boleta {

    /** Valor de "ocupa" mientras la boleta está vigente; null cuando se anula (libera la silla). */
    public static final Byte OCUPA = 1;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_boleta")
    private Integer id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_reserva")
    private Reserva reserva;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "id_funcion")
    private Funcion funcion;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_silla")
    private Silla silla;

    @Column(nullable = false, unique = true, length = 36)
    private String codigo = UUID.randomUUID().toString();

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal precio;

    @Column(nullable = false)
    private boolean usada;

    @Column(name = "fecha_ingreso")
    private LocalDateTime fechaIngreso;

    /**
     * La restricción única (id_funcion, id_silla, ocupa) de la base impide vender dos veces
     * la misma silla: dos boletas vigentes chocan; las anuladas (ocupa = null) no.
     */
    private Byte ocupa = OCUPA;

    protected Boleta() {
    }

    public Boleta(Reserva reserva, Silla silla, BigDecimal precio) {
        this.reserva = reserva;
        this.funcion = reserva.getFuncion();
        this.silla = silla;
        this.precio = precio;
    }

    public void anular() {
        this.ocupa = null;
    }

    /** HU-13: la boleta se usa una sola vez al entrar a la sala. */
    public void marcarIngreso() {
        this.usada = true;
        this.fechaIngreso = LocalDateTime.now();
    }

    public Integer getId() { return id; }
    public Reserva getReserva() { return reserva; }
    public Funcion getFuncion() { return funcion; }
    public Silla getSilla() { return silla; }
    public String getCodigo() { return codigo; }
    public BigDecimal getPrecio() { return precio; }
    public boolean isUsada() { return usada; }
    public LocalDateTime getFechaIngreso() { return fechaIngreso; }
    public Byte getOcupa() { return ocupa; }
}
