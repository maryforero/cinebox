package co.edu.uts.cinebox.modelo;

import java.util.LinkedHashSet;
import java.util.Set;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;

@Entity
@Table(name = "cb_pelicula")
public class Pelicula {

    public static final String ACTIVA = "ACTIVA";
    public static final String INACTIVA = "INACTIVA";

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_pelicula")
    private Integer id;

    @Column(nullable = false, length = 120)
    private String titulo;

    @Column(name = "anio_estreno", nullable = false)
    private int anioEstreno;

    @Column(nullable = false, length = 1000)
    private String sinopsis;

    @Column(name = "duracion_min", nullable = false)
    private int duracionMin;

    @ManyToOne(optional = false)
    @JoinColumn(name = "id_clasificacion")
    private Clasificacion clasificacion;

    /** Relación muchos a muchos con Genero a través de la tabla pelicula_genero. */
    @ManyToMany
    @JoinTable(name = "cb_pelicula_genero",
            joinColumns = @JoinColumn(name = "id_pelicula"),
            inverseJoinColumns = @JoinColumn(name = "id_genero"))
    @OrderBy("nombre")
    private Set<Genero> generos = new LinkedHashSet<>();

    @Lob
    @Basic(fetch = FetchType.LAZY)
    @Column(columnDefinition = "MEDIUMBLOB")
    private byte[] poster;

    @Column(name = "poster_tipo", length = 20)
    private String posterTipo;

    @Column(nullable = false, length = 10)
    private String estado = ACTIVA;

    public boolean isActiva() {
        return ACTIVA.equals(estado);
    }

    public boolean tienePoster() {
        return posterTipo != null;
    }

    public Integer getId() { return id; }
    public String getTitulo() { return titulo; }
    public void setTitulo(String titulo) { this.titulo = titulo; }
    public int getAnioEstreno() { return anioEstreno; }
    public void setAnioEstreno(int anioEstreno) { this.anioEstreno = anioEstreno; }
    public String getSinopsis() { return sinopsis; }
    public void setSinopsis(String sinopsis) { this.sinopsis = sinopsis; }
    public int getDuracionMin() { return duracionMin; }
    public void setDuracionMin(int duracionMin) { this.duracionMin = duracionMin; }
    public Clasificacion getClasificacion() { return clasificacion; }
    public void setClasificacion(Clasificacion clasificacion) { this.clasificacion = clasificacion; }
    public Set<Genero> getGeneros() { return generos; }
    public void setGeneros(Set<Genero> generos) { this.generos = generos; }
    public byte[] getPoster() { return poster; }
    public void setPoster(byte[] poster) { this.poster = poster; }
    public String getPosterTipo() { return posterTipo; }
    public void setPosterTipo(String posterTipo) { this.posterTipo = posterTipo; }
    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
