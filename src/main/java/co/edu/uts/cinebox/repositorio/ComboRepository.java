package co.edu.uts.cinebox.repositorio;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import co.edu.uts.cinebox.modelo.Combo;

public interface ComboRepository extends JpaRepository<Combo, Integer> {

    /** Combos con sus productos en una sola consulta. */
    @Query("select distinct c from Combo c left join fetch c.productos cp left join fetch cp.producto order by c.nombre")
    List<Combo> listarConProductos();

    boolean existsByNombreIgnoreCase(String nombre);
}
