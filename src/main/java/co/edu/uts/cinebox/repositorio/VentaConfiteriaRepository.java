package co.edu.uts.cinebox.repositorio;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import co.edu.uts.cinebox.modelo.VentaConfiteria;

public interface VentaConfiteriaRepository extends JpaRepository<VentaConfiteria, Integer> {

    /** Ids de las ventas más recientes (paginar y traer los detalles en una sola consulta no es portable a MariaDB). */
    @Query("select v.id from VentaConfiteria v order by v.fecha desc")
    List<Integer> idsRecientes(Pageable pagina);

    @Query("""
            select distinct v from VentaConfiteria v join fetch v.vendedor left join fetch v.detalles d
            left join fetch d.producto left join fetch d.combo where v.id in :ids order by v.fecha desc""")
    List<VentaConfiteria> conDetalles(@Param("ids") List<Integer> ids);

    @Query("""
            select v from VentaConfiteria v join fetch v.vendedor left join fetch v.detalles d
            left join fetch d.producto left join fetch d.combo where v.id = :id""")
    java.util.Optional<VentaConfiteria> buscarCompleta(@Param("id") Integer id);

    /** HU-16: total y número de ventas de confitería en un rango de fechas. */
    @Query("select coalesce(sum(v.total), 0), count(v) from VentaConfiteria v where v.fecha >= :desde and v.fecha < :hasta")
    List<Object[]> totales(@Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta);
}
