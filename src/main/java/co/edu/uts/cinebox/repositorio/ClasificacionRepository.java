package co.edu.uts.cinebox.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import co.edu.uts.cinebox.modelo.Clasificacion;

public interface ClasificacionRepository extends JpaRepository<Clasificacion, Integer> {

    List<Clasificacion> findAllByOrderByEdadMinimaAsc();
}
