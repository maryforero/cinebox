package co.edu.uts.cinebox.repositorio;

import org.springframework.data.jpa.repository.JpaRepository;

import co.edu.uts.cinebox.modelo.Perfil;

public interface PerfilRepository extends JpaRepository<Perfil, Integer> {

    boolean existsByDocumento(String documento);

    java.util.Optional<Perfil> findByUsuarioId(Integer idUsuario);
}
