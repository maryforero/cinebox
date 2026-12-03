package co.edu.uts.cinebox.repositorio;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import co.edu.uts.cinebox.modelo.Auditoria;

public interface AuditoriaRepository extends JpaRepository<Auditoria, Integer> {

    List<Auditoria> findTop20ByOrderByIdDesc();

    /** HU-18: filtros opcionales por usuario, acción, entidad y rango de fechas (REQ-18.2). */
    @Query("""
            select a from Auditoria a
            where (:correo is null or lower(a.correoUsuario) like lower(concat('%', :correo, '%')))
              and (:accion is null or a.accion = :accion)
              and (:entidad is null or a.entidad = :entidad)
              and (:desde is null or a.fecha >= :desde)
              and (:hasta is null or a.fecha < :hasta)
            order by a.id desc""")
    Page<Auditoria> buscar(@Param("correo") String correo, @Param("accion") String accion, @Param("entidad") String entidad,
                           @Param("desde") LocalDateTime desde, @Param("hasta") LocalDateTime hasta, Pageable pagina);

    @Query("select distinct a.accion from Auditoria a order by a.accion")
    List<String> acciones();

    @Query("select distinct a.entidad from Auditoria a where a.entidad is not null order by a.entidad")
    List<String> entidades();
}
