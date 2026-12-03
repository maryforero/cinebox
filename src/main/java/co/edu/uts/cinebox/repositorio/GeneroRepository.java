package co.edu.uts.cinebox.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import co.edu.uts.cinebox.modelo.Genero;

public interface GeneroRepository extends JpaRepository<Genero, Integer> {

    List<Genero> findAllByOrderByNombreAsc();
}
