package co.edu.uts.cinebox.servicio;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import co.edu.uts.cinebox.modelo.Boleta;
import co.edu.uts.cinebox.modelo.Reserva;

/**
 * HU-10 (REQ-10.2): envía la boleta con sus códigos QR por correo.
 * RN-28: si el correo no está configurado o falla, la compra sigue siendo válida
 * y la boleta se descarga desde «Mis reservas».
 */
@Service
public class CorreoService {

    private static final Logger LOG = LoggerFactory.getLogger(CorreoService.class);
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("EEEE d 'de' MMMM, h:mm a", Locale.forLanguageTag("es-CO"));

    private final ObjectProvider<JavaMailSender> remitente;
    private final QrService qr;
    private final String desde;

    public CorreoService(ObjectProvider<JavaMailSender> remitente, QrService qr,
                         @Value("${spring.mail.username:}") String desde) {
        this.remitente = remitente;
        this.qr = qr;
        this.desde = desde;
    }

    /** Devuelve true si el correo salió. */
    public boolean enviarBoletas(Reserva r, String para) {
        JavaMailSender correo = remitente.getIfAvailable();
        if (correo == null || para == null) {
            LOG.info("Correo no configurado: la reserva {} se consulta en «Mis reservas»", r.getCodigo());
            return false;
        }
        try {
            var mensaje = correo.createMimeMessage();
            var ayudante = new MimeMessageHelper(mensaje, true, "UTF-8");
            ayudante.setFrom(desde);
            ayudante.setTo(para);
            ayudante.setSubject("Tus boletas CineBox · " + r.getFuncion().getPelicula().getTitulo());
            ayudante.setText("""
                    ¡Gracias por tu compra en CineBox!

                    Película: %s
                    Sala: %s
                    Función: %s
                    Sillas: %s
                    Código de reserva: %s

                    Adjuntamos un código QR por cada silla. Muéstralo en la entrada.
                    """.formatted(r.getFuncion().getPelicula().getTitulo(), r.getFuncion().getSala().getNombre(),
                    r.getFuncion().getInicio().format(FECHA), r.getSillasTexto(), r.getCodigo()));
            for (Boleta b : r.getBoletas()) {
                ayudante.addAttachment("boleta-" + b.getSilla().getEtiqueta() + ".png",
                        new ByteArrayResource(qr.png(b.getCodigo())), "image/png");
            }
            correo.send(mensaje);
            return true;
        } catch (Exception e) {
            LOG.warn("No se pudo enviar el correo de la reserva {}: {}", r.getCodigo(), e.getMessage());
            return false;
        }
    }
}
