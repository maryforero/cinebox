package co.edu.uts.cinebox.servicio;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import org.junit.jupiter.api.Test;

import co.edu.uts.cinebox.modelo.Silla;

/** Pruebas unitarias de las reglas RN-13 y RN-14 (HU-06, CP-12). No usan base de datos. */
class SalaServiceTest {

    @Test
    void salaDeOchoPorDiezConDosFilasPreferencialesTiene80Sillas() {
        List<Silla> sillas = SalaService.generarSillas(8, 10, 2);

        assertEquals(80, sillas.size());
        assertEquals(20, sillas.stream().filter(s -> Silla.PREFERENCIAL.equals(s.getTipo())).count());
    }

    @Test
    void lasFilasSeNombranDesdeAYLasSillasDesde1() {
        List<Silla> sillas = SalaService.generarSillas(3, 4, 0);

        assertEquals("A1", sillas.get(0).getEtiqueta());
        assertEquals("C4", sillas.get(sillas.size() - 1).getEtiqueta());
    }

    @Test
    void lasPreferencialesSonLasUltimasFilas() {
        List<Silla> sillas = SalaService.generarSillas(5, 4, 1);

        assertEquals(Silla.GENERAL, sillas.get(15).getTipo());       // D4
        assertEquals(Silla.PREFERENCIAL, sillas.get(16).getTipo());  // E1
    }
}
