package co.edu.uts.cinebox.modelo;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Función: una película en una sala, una fecha y una hora (HU-07). */
@Entity
@Table(name = "cb_funcion")
public class Funcion {

    public static final String PROGRAMADA = "PROGRAMADA";
    public static final String CANCELADA = "CANCELADA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_funcion")
    private Integer id;

    /** Relación muchos a uno: muchas funciones de una misma película. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_pelicula")
    private Pelicula pelicula;

    /** Relación muchos a uno: muchas funciones en una misma sala. */
    @ManyToOne(optional = false)
    @JoinColumn(name = "id_sala")
    private Sala sala;

    @Column(nullable = false)
    private LocalDate fecha;

    @Column(name = "hora_inicio", nullable = false)
    private LocalTime horaInicio;

    /** RN-16: hora de inicio + duración de la película + 20 minutos de limpieza. */
    @Column(name = "hora_fin", nullable = false)
    private LocalTime horaFin;

    @Column(nullable = false, length = 5)
    private String formato;

    @Column(name = "precio_base", nullable = false, precision = 10, scale = 2)
    private BigDecimal precioBase;

    @Column(nullable = false, length = 15)
    private String estado = PROGRAMADA;

    public LocalDateTime getInicio() {
        return LocalDateTime.of(fecha, horaInicio);
    }

    /** Fin real, aunque la función termine después de medianoche. */
    public LocalDateTime getFin() {
        LocalDateTime fin = LocalDateTime.of(fecha, horaFin);
        return fin.isAfter(getInicio()) ? fin : fin.plusDays(1);
    }

    public boolean isProgramada() {
        return PROGRAMADA.equals(estado);
    }

    public Integer getId() { return id; }
    public Pelicula getPelicula() { return pelicula; }
    public void setPelicula(Pelicula pelicula) { this.pelicula = pelicula; }
    public Sala getSala() { return sala; }
    public void setSala(Sala sala) { this.sala = sala; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public LocalTime getHoraFin() { return horaFin; }
    public void setHoraFin(LocalTime horaFin) { this.horaFin = horaFin; }
    public String getFormato() { return formato; }
    public void setFormato(String formato) { this.formato = formato; }
    public BigDecimal getPrecioBase() { return precioBase; }
    public void setPrecioBase(BigDecimal precioBase) { this.precioBase = precioBase; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
