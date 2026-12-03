package co.edu.uts.cinebox.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import co.edu.uts.cinebox.modelo.TipoSala;

public interface TipoSalaRepository extends JpaRepository<TipoSala, Integer> {

    List<TipoSala> findAllByOrderByIdAsc();
}
