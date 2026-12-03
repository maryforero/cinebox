package co.edu.uts.cinebox.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos del formulario de salas (HU-06). */
public class SalaForm {

    private Integer id;

    @NotBlank(message = "El nombre es obligatorio")
    @Size(max = 40, message = "El nombre puede tener máximo 40 caracteres")
    private String nombre;

    @NotNull(message = "Selecciona el tipo de sala")
    private Integer idTipo;

    @NotNull(message = "Indica el número de filas")
    @Min(value = 3, message = "La sala debe tener entre 3 y 15 filas")
    @Max(value = 15, message = "La sala debe tener entre 3 y 15 filas")
    private Integer filas = 8;

    @NotNull(message = "Indica el número de columnas")
    @Min(value = 4, message = "La sala debe tener entre 4 y 20 columnas")
    @Max(value = 20, message = "La sala debe tener entre 4 y 20 columnas")
    private Integer columnas = 10;

    @NotNull(message = "Indica las filas preferenciales")
    @Min(value = 0, message = "Las filas preferenciales van de 0 a 5")
    @Max(value = 5, message = "Las filas preferenciales van de 0 a 5")
    private Integer filasPreferenciales = 2;

    private boolean activa = true;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public Integer getIdTipo() { return idTipo; }
    public void setIdTipo(Integer idTipo) { this.idTipo = idTipo; }
    public Integer getFilas() { return filas; }
    public void setFilas(Integer filas) { this.filas = filas; }
    public Integer getColumnas() { return columnas; }
    public void setColumnas(Integer columnas) { this.columnas = columnas; }
    public Integer getFilasPreferenciales() { return filasPreferenciales; }
    public void setFilasPreferenciales(Integer filasPreferenciales) { this.filasPreferenciales = filasPreferenciales; }
    public boolean isActiva() { return activa; }
    public void setActiva(boolean activa) { this.activa = activa; }
}
