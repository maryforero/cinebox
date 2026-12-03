package co.edu.uts.cinebox.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cb_clasificacion")
public class Clasificacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_clasificacion")
    private Integer id;

    @Column(nullable = false, unique = true, length = 10)
    private String nombre;

    @Column(name = "edad_minima", nullable = false)
    private int edadMinima;

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public int getEdadMinima() { return edadMinima; }
}
