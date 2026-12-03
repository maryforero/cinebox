package co.edu.uts.cinebox.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import org.springframework.format.annotation.DateTimeFormat;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

/** Datos del formulario para programar una función (HU-07). */
public class FuncionForm {

    @NotNull(message = "Selecciona la película")
    private Integer idPelicula;

    @NotNull(message = "Selecciona la sala")
    private Integer idSala;

    @NotNull(message = "La fecha es obligatoria")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate fecha;

    @NotNull(message = "La hora de inicio es obligatoria")
    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime horaInicio;

    @NotBlank(message = "Selecciona el formato")
    @Pattern(regexp = "2D|3D", message = "El formato debe ser 2D o 3D")
    private String formato = "2D";

    @NotNull(message = "El precio base es obligatorio")
    @DecimalMin(value = "8000", message = "El precio base debe estar entre 8.000 y 40.000 pesos")
    @DecimalMax(value = "40000", message = "El precio base debe estar entre 8.000 y 40.000 pesos")
    private BigDecimal precioBase;

    public Integer getIdPelicula() { return idPelicula; }
    public void setIdPelicula(Integer idPelicula) { this.idPelicula = idPelicula; }
    public Integer getIdSala() { return idSala; }
    public void setIdSala(Integer idSala) { this.idSala = idSala; }
    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }
    public LocalTime getHoraInicio() { return horaInicio; }
    public void setHoraInicio(LocalTime horaInicio) { this.horaInicio = horaInicio; }
    public String getFormato() { return formato; }
    public void setFormato(String formato) { this.formato = formato; }
    public BigDecimal getPrecioBase() { return precioBase; }
    public void setPrecioBase(BigDecimal precioBase) { this.precioBase = precioBase; }
}
