package co.edu.uts.cinebox.repositorio;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import co.edu.uts.cinebox.modelo.Funcion;

public interface FuncionRepository extends JpaRepository<Funcion, Integer> {

    /** Funciones desde una fecha, con película y sala en la misma consulta. */
    @Query("""
            select f from Funcion f join fetch f.pelicula join fetch f.sala s join fetch s.tipo
            where f.fecha >= :desde order by f.fecha, f.horaInicio, s.nombre""")
    List<Funcion> listarDesde(@Param("desde") LocalDate desde);

    /** HU-16: funciones programadas en un rango de fechas, con película y sala. */
    @Query("""
            select f from Funcion f join fetch f.pelicula join fetch f.sala
            where f.estado = 'PROGRAMADA' and f.fecha between :desde and :hasta order by f.fecha, f.horaInicio""")
    List<Funcion> programadasEntre(@Param("desde") LocalDate desde, @Param("hasta") LocalDate hasta);

    /** Funciones programadas de una sala en un rango de fechas (para revisar cruces, RN-17). */
    @Query("""
            select f from Funcion f join fetch f.pelicula
            where f.sala.id = :idSala and f.estado = 'PROGRAMADA' and f.fecha between :desde and :hasta""")
    List<Funcion> programadasDeSala(@Param("idSala") Integer idSala, @Param("desde") LocalDate desde,
                                    @Param("hasta") LocalDate hasta);

    /** Cartelera de un día: funciones programadas de películas activas (HU-08). */
    @Query("""
            select distinct f from Funcion f join fetch f.pelicula p join fetch p.clasificacion
            left join fetch p.generos join fetch f.sala s join fetch s.tipo
            where f.fecha = :fecha and f.estado = 'PROGRAMADA' and p.estado = 'ACTIVA'
            order by p.titulo, f.horaInicio""")
    List<Funcion> cartelera(@Param("fecha") LocalDate fecha);

    @Query("""
            select f from Funcion f join fetch f.pelicula p join fetch p.clasificacion
            join fetch f.sala s join fetch s.tipo where f.id = :id""")
    Optional<Funcion> buscarCompleta(@Param("id") Integer id);

    /**
     * Bloqueo pesimista de la fila de la función: dos ventas de la misma función se hacen en fila (HU-09).
     * SELECT ... FOR UPDATE simple, válido en MySQL 8 (Clever Cloud) y en MariaDB (XAMPP).
     */
    @Query(value = "select id_funcion from cb_funcion where id_funcion = :id for update", nativeQuery = true)
    Optional<Integer> bloquear(@Param("id") Integer id);
}
