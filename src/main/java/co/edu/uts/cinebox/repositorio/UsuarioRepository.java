package co.edu.uts.cinebox.repositorio;

import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import co.edu.uts.cinebox.modelo.Usuario;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {

    /** Trae el rol en la misma consulta (join fetch) para no ir dos veces a la base. */
    @Query("select u from Usuario u join fetch u.rol where lower(u.correo) = lower(:correo)")
    Optional<Usuario> findByCorreoIgnoreCase(@Param("correo") String correo);

    boolean existsByCorreoIgnoreCase(String correo);

    long countByRolNombreAndActivoTrue(String rol);

    /** Listado del administrador con filtros opcionales por rol y estado. */
    @Query(value = """
            select u from Usuario u join fetch u.rol
            where (:idRol is null or u.rol.id = :idRol)
              and (:activo is null or u.activo = :activo)
            order by u.nombre""",
            countQuery = """
            select count(u) from Usuario u
            where (:idRol is null or u.rol.id = :idRol)
              and (:activo is null or u.activo = :activo)""")
    Page<Usuario> buscar(@Param("idRol") Integer idRol, @Param("activo") Boolean activo, Pageable pagina);
}
