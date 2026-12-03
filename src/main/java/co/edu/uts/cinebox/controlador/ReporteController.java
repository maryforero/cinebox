package co.edu.uts.cinebox.controlador;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import co.edu.uts.cinebox.servicio.PeliculaService;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.ReporteService;

/** HU-16: reportes del Gerente (solo consulta). */
@Controller
public class ReporteController {

    private final ReporteService reportes;
    private final PeliculaService peliculas;

    public ReporteController(ReporteService reportes, PeliculaService peliculas) {
        this.reportes = reportes;
        this.peliculas = peliculas;
    }

    @GetMapping("/gerencia/reportes")
    public String reporte(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                          @RequestParam(required = false) Integer pelicula, Model model) {
        LocalDate d = desde != null ? desde : LocalDate.now().minusDays(7);
        LocalDate h = hasta != null ? hasta : LocalDate.now().plusDays(6);
        model.addAttribute("desde", d);
        model.addAttribute("hasta", h);
        model.addAttribute("pelicula", pelicula);
        model.addAttribute("peliculas", peliculas.listar());
        try {
            model.addAttribute("reporte", reportes.generar(d, h, pelicula));
        } catch (ReglaNegocioException e) {
            model.addAttribute("mensajeError", e.getMessage());
        }
        return "gerencia/reportes";
    }

    @GetMapping("/gerencia/reportes.csv")
    public ResponseEntity<byte[]> csv(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
                                      @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
                                      @RequestParam(required = false) Integer pelicula) {
        String contenido = reportes.csv(reportes.generar(desde, hasta, pelicula));
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"reporte-cinebox-" + desde + "-a-" + hasta + ".csv\"")
                .contentType(new MediaType("text", "csv", StandardCharsets.UTF_8))
                .body(contenido.getBytes(StandardCharsets.UTF_8));
    }
}
