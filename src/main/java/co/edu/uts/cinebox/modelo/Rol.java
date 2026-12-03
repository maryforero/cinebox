package co.edu.uts.cinebox.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Rol de usuario. Los roles se leen de la tabla rol; no hay valores fijos en el código. */
@Entity
@Table(name = "cb_rol")
public class Rol {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rol")
    private Integer id;

    @Column(nullable = false, unique = true, length = 30)
    private String nombre;

    public Integer getId() { return id; }
    public void setId(Integer id) { this.id = id; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    /** Nombre para mostrar en pantalla: "PROGRAMADOR" -> "Programador". */
    public String getNombreVisible() {
        return switch (nombre) {
            case "PROGRAMADOR" -> "Programador de cartelera";
            case "CONFITERIA" -> "Encargado de confitería";
            default -> nombre.charAt(0) + nombre.substring(1).toLowerCase();
        };
    }
}
