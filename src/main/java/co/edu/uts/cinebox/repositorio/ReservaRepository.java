package co.edu.uts.cinebox.repositorio;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import co.edu.uts.cinebox.modelo.Reserva;

public interface ReservaRepository extends JpaRepository<Reserva, Integer> {

    /** Reservas de un cliente con función, película, sala y sillas en una sola consulta. */
    @Query("""
            select distinct r from Reserva r join fetch r.funcion f join fetch f.pelicula join fetch f.sala
            left join fetch r.boletas b left join fetch b.silla
            where r.usuario.id = :idUsuario order by r.fechaCreacion desc""")
    List<Reserva> deUsuario(@Param("idUsuario") Integer idUsuario);

    @Query("""
            select r from Reserva r join fetch r.funcion f join fetch f.pelicula join fetch f.sala s join fetch s.tipo
            left join fetch r.usuario left join fetch r.boletas b left join fetch b.silla
            where r.id = :id""")
    Optional<Reserva> buscarCompleta(@Param("id") Integer id);

    @Query("""
            select r from Reserva r join fetch r.funcion f join fetch f.pelicula join fetch f.sala
            left join fetch r.usuario left join fetch r.boletas b left join fetch b.silla
            where upper(r.codigo) = upper(:codigo)""")
    Optional<Reserva> buscarPorCodigo(@Param("codigo") String codigo);

    boolean existsByCodigo(String codigo);

    /** REQ-09.5: primero se liberan las sillas de las reservas pendientes que ya vencieron... */
    @Modifying
    @Query("""
            update Boleta b set b.ocupa = null where b.reserva.id in
            (select r.id from Reserva r where r.estado = 'PENDIENTE' and r.venceEn < :ahora)""")
    int liberarSillasVencidas(@Param("ahora") LocalDateTime ahora);

    /** ...y luego esas reservas pasan a VENCIDA. */
    @Modifying
    @Query("update Reserva r set r.estado = 'VENCIDA' where r.estado = 'PENDIENTE' and r.venceEn < :ahora")
    int marcarVencidas(@Param("ahora") LocalDateTime ahora);
}
