package co.edu.uts.cinebox.controlador;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import co.edu.uts.cinebox.modelo.Boleta;
import co.edu.uts.cinebox.repositorio.BoletaRepository;
import co.edu.uts.cinebox.servicio.QrService;
import co.edu.uts.cinebox.servicio.ReservaService;

/** Imagen QR de una boleta: la ve su dueño, el Taquillero o el Administrador. */
@Controller
public class BoletaController {

    private final BoletaRepository boletas;
    private final QrService qr;

    public BoletaController(BoletaRepository boletas, QrService qr) {
        this.boletas = boletas;
        this.qr = qr;
    }

    @GetMapping("/boletas/{codigo}/qr.png")
    public ResponseEntity<byte[]> qr(@PathVariable String codigo, Authentication auth) {
        Boleta b = boletas.buscarPorCodigo(codigo).orElse(null);
        if (b == null) {
            return ResponseEntity.notFound().build();
        }
        boolean personal = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_TAQUILLERO") || a.getAuthority().equals("ROLE_ADMINISTRADOR"));
        boolean dueno = b.getReserva().getUsuario() != null && b.getReserva().getUsuario().getCorreo().equalsIgnoreCase(auth.getName());
        if (!personal && !dueno) {
            throw new ReservaService.AccesoDenegadoException();
        }
        return ResponseEntity.ok().contentType(MediaType.IMAGE_PNG).body(qr.png(b.getCodigo()));
    }
}
