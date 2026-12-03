package co.edu.uts.cinebox.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import co.edu.uts.cinebox.modelo.Pelicula;

public interface PeliculaRepository extends JpaRepository<Pelicula, Integer> {

    @Query("select distinct p from Pelicula p left join fetch p.generos join fetch p.clasificacion order by p.titulo")
    List<Pelicula> listarConGeneros();

    @Query("select distinct p from Pelicula p left join fetch p.generos join fetch p.clasificacion where p.estado = 'ACTIVA' order by p.titulo")
    List<Pelicula> listarActivas();

    boolean existsByTituloIgnoreCaseAndAnioEstreno(String titulo, int anioEstreno);

    boolean existsByTituloIgnoreCaseAndAnioEstrenoAndIdNot(String titulo, int anioEstreno, Integer id);

    /** RN-12: funciones programadas desde hoy en adelante (la tabla funcion se llena en el Sprint 2). */
    @Query(value = "select count(*) from cb_funcion where id_pelicula = :id and fecha >= curdate() and estado = 'PROGRAMADA'",
            nativeQuery = true)
    long contarFuncionesFuturas(@Param("id") Integer idPelicula);
}
