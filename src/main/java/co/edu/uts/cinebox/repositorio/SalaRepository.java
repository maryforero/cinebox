package co.edu.uts.cinebox.repositorio;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import co.edu.uts.cinebox.modelo.Sala;

public interface SalaRepository extends JpaRepository<Sala, Integer> {

    @Query("select s from Sala s join fetch s.tipo order by s.nombre")
    List<Sala> listarTodas();

    @Query("select distinct s from Sala s join fetch s.tipo left join fetch s.sillas where s.id = :id")
    Optional<Sala> buscarConSillas(@Param("id") Integer id);

    boolean existsByNombreIgnoreCase(String nombre);

    boolean existsByNombreIgnoreCaseAndIdNot(String nombre, Integer id);

    /** RN-15: funciones futuras de la sala (la tabla funcion se llena en el Sprint 2). */
    @Query(value = "select count(*) from cb_funcion where id_sala = :id and fecha >= curdate() and estado = 'PROGRAMADA'",
            nativeQuery = true)
    long contarFuncionesFuturas(@Param("id") Integer idSala);

    /** Cualquier función, pasada o futura: si existe, las sillas ya tienen historia y no se regeneran. */
    @Query(value = "select count(*) from cb_funcion where id_sala = :id", nativeQuery = true)
    long contarFunciones(@Param("id") Integer idSala);
}
