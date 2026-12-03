package co.edu.uts.cinebox.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cb_tipo_sala")
public class TipoSala {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_tipo_sala")
    private Integer id;

    @Column(nullable = false, unique = true, length = 20)
    private String nombre;

    /** Valor que se suma al precio base en las salas de este tipo. */
    @Column(nullable = false)
    private int recargo;

    public Integer getId() { return id; }
    public String getNombre() { return nombre; }
    public int getRecargo() { return recargo; }
}
