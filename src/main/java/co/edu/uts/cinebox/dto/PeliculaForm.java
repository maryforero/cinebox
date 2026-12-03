package co.edu.uts.cinebox.dto;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Datos del formulario de películas (HU-05). El póster llega aparte como archivo. */
public class PeliculaForm {

    private Integer id;

    @NotBlank(message = "El título es obligatorio")
    @Size(min = 2, max = 120, message = "El título debe tener entre 2 y 120 caracteres")
    private String titulo;

    @NotNull(message = "El año de estreno es obligatorio")
    @Min(value = 1900, message = "El año de estreno no es válido")
    @Max(value = 2100, message = "El año de estreno no es válido")
    private Integer anioEstreno;

    @NotBlank(message = "La sinopsis es obligatoria")
    @Size(max = 1000, message = "La sinopsis puede tener máximo 1000 caracteres")
    private String sinopsis;

    @NotNull(message = "La duración es obligatoria")
    @Min(value = 60, message = "La duración debe estar entre 60 y 240 minutos")
    @Max(value = 240, message = "La duración debe estar entre 60 y 240 minutos")
    private Integer duracionMin;

    @NotNull(message = "Selecciona la clasificación")
    private Integer idClasificacion;

    @NotEmpty(message = "Selecciona al menos un género")
    private List<Integer> idGeneros = new ArrayList<>();

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public Integer getAnioEstreno() { return anioEstreno; }
    public void setAnioEstreno(Integer anioEstreno) { this.anioEstreno = anioEstreno; }
    public String getSinopsis() { return sinopsis; }
    public void setSinopsis(String sinopsis) { this.sinopsis = sinopsis; }
    public Integer getDuracionMin() { return duracionMin; }
    public void setDuracionMin(Integer duracionMin) { this.duracionMin = duracionMin; }
    public Integer getIdClasificacion() { return idClasificacion; }
    public void setIdClasificacion(Integer idClasificacion) { this.idClasificacion = idClasificacion; }
    public List<Integer> getIdGeneros() { return idGeneros; }
    public void setIdGeneros(List<Integer> idGeneros) { this.idGeneros = idGeneros; }
}
