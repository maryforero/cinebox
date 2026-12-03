package co.edu.uts.cinebox.servicio;

import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.cinebox.modelo.Auditoria;
import co.edu.uts.cinebox.modelo.Usuario;
import co.edu.uts.cinebox.repositorio.AuditoriaRepository;
import co.edu.uts.cinebox.repositorio.UsuarioRepository;

/** C-08: toda operación que crea, modifica, anula o valida algo deja un registro en la tabla auditoria. */
@Service
public class AuditoriaService {

    private final AuditoriaRepository auditorias;
    private final UsuarioRepository usuarios;

    public AuditoriaService(AuditoriaRepository auditorias, UsuarioRepository usuarios) {
        this.auditorias = auditorias;
        this.usuarios = usuarios;
    }

    /** Registra la acción a nombre del usuario que tiene la sesión abierta. */
    @Transactional
    public void registrar(String accion, String entidad, Integer idEntidad, String detalle) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String correo = (auth != null && auth.isAuthenticated()) ? auth.getName() : "anónimo";
        registrarComo(correo, accion, entidad, idEntidad, detalle);
    }

    /** Registra la acción a nombre de un correo dado (por ejemplo, en un intento de inicio de sesión). */
    @Transactional
    public void registrarComo(String correo, String accion, String entidad, Integer idEntidad, String detalle) {
        guardar(usuarios.findByCorreoIgnoreCase(correo).orElse(null), correo, accion, entidad, idEntidad, detalle);
    }

    /** Registra la acción de un usuario ya cargado, sin volver a buscarlo en la base. */
    @Transactional
    public void registrarPara(Usuario usuario, String accion, String entidad, Integer idEntidad, String detalle) {
        guardar(usuario, usuario.getCorreo(), accion, entidad, idEntidad, detalle);
    }

    private void guardar(Usuario usuario, String correo, String accion, String entidad, Integer idEntidad, String detalle) {
        Auditoria a = new Auditoria();
        a.setCorreoUsuario(correo);
        a.setUsuario(usuario);
        a.setAccion(accion);
        a.setEntidad(entidad);
        a.setIdEntidad(idEntidad);
        a.setDetalle(detalle != null && detalle.length() > 500 ? detalle.substring(0, 500) : detalle);
        auditorias.save(a);
    }

    @Transactional(readOnly = true)
    public List<Auditoria> ultimas() {
        return auditorias.findTop20ByOrderByIdDesc();
    }

    /** HU-18 (REQ-18.1): de la más reciente a la más antigua, de 20 en 20. RN-48: solo lectura. */
    @Transactional(readOnly = true)
    public org.springframework.data.domain.Page<Auditoria> buscar(String correo, String accion, String entidad,
                                                                  java.time.LocalDate desde, java.time.LocalDate hasta, int pagina) {
        return auditorias.buscar(vacioANull(correo), vacioANull(accion), vacioANull(entidad),
                desde == null ? null : desde.atStartOfDay(), hasta == null ? null : hasta.plusDays(1).atStartOfDay(),
                org.springframework.data.domain.PageRequest.of(Math.max(pagina, 0), 20));
    }

    @Transactional(readOnly = true)
    public List<String> acciones() {
        return auditorias.acciones();
    }

    @Transactional(readOnly = true)
    public List<String> entidades() {
        return auditorias.entidades();
    }

    private static String vacioANull(String texto) {
        return texto == null || texto.isBlank() ? null : texto.trim();
    }
}
