package co.edu.uts.cinebox.repositorio;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import co.edu.uts.cinebox.modelo.Boleta;

public interface BoletaRepository extends JpaRepository<Boleta, Integer> {

    /** Sillas ocupadas de una función: boletas vigentes (pagadas o en reserva pendiente). */
    @Query("select b.silla.id from Boleta b where b.funcion.id = :idFuncion and b.ocupa = 1")
    List<Integer> sillasOcupadas(@Param("idFuncion") Integer idFuncion);

    /** Sillas ocupadas por función, en una sola consulta para toda la cartelera. */
    @Query("select b.funcion.id, count(b) from Boleta b where b.funcion.id in :ids and b.ocupa = 1 group by b.funcion.id")
    List<Object[]> ocupadasPorFuncion(@Param("ids") Collection<Integer> idsFunciones);

    /** HU-16 (RN-43): boletas pagadas e ingresos por función en un rango de fechas, agrupado en la base. */
    @Query("""
            select b.funcion.id, count(b), coalesce(sum(b.precio), 0) from Boleta b
            where b.ocupa = 1 and b.reserva.estado = 'PAGADA' and b.funcion.fecha between :desde and :hasta
            group by b.funcion.id""")
    List<Object[]> vendidasPorFuncion(@Param("desde") java.time.LocalDate desde, @Param("hasta") java.time.LocalDate hasta);

    /** RN-19: boletas vendidas (pagadas) de una función. */
    @Query("select count(b) from Boleta b where b.funcion.id = :idFuncion and b.ocupa = 1 and b.reserva.estado = 'PAGADA'")
    long vendidas(@Param("idFuncion") Integer idFuncion);

    @Query("select b from Boleta b join fetch b.reserva r left join fetch r.usuario where b.codigo = :codigo")
    Optional<Boleta> buscarPorCodigo(@Param("codigo") String codigo);

    /** HU-13: boleta con su función, película, sala y silla para validar el ingreso. */
    @Query("""
            select b from Boleta b join fetch b.reserva r join fetch b.funcion f join fetch f.pelicula
            join fetch f.sala join fetch b.silla where b.codigo = :codigo""")
    Optional<Boleta> buscarParaIngreso(@Param("codigo") String codigo);
}
