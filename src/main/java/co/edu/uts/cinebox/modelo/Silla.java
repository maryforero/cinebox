package co.edu.uts.cinebox.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "cb_silla")
public class Silla {

    public static final String GENERAL = "GENERAL";
    public static final String PREFERENCIAL = "PREFERENCIAL";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_silla")
    private Integer id;

    @Column(nullable = false, length = 2)
    private String fila;

    @Column(nullable = false)
    private int numero;

    @Column(nullable = false, length = 15)
    private String tipo;

    protected Silla() {
    }

    public Silla(String fila, int numero, String tipo) {
        this.fila = fila;
        this.numero = numero;
        this.tipo = tipo;
    }

    public String getEtiqueta() {
        return fila + numero;
    }

    public Integer getId() { return id; }
    public String getFila() { return fila; }
    public int getNumero() { return numero; }
    public String getTipo() { return tipo; }
}
