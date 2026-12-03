package co.edu.uts.cinebox.servicio;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import co.edu.uts.cinebox.dto.RegistroForm;
import co.edu.uts.cinebox.dto.UsuarioForm;
import co.edu.uts.cinebox.modelo.Perfil;
import co.edu.uts.cinebox.modelo.Rol;
import co.edu.uts.cinebox.modelo.Usuario;
import co.edu.uts.cinebox.repositorio.PerfilRepository;
import co.edu.uts.cinebox.repositorio.RolRepository;
import co.edu.uts.cinebox.repositorio.UsuarioRepository;

/** HU-01 (inicio de sesión), HU-02 (registro de clientes) y HU-03 (gestión de usuarios). */
@Service
public class UsuarioService implements UserDetailsService {

    static final int MAX_INTENTOS = 5;          // RN-02
    static final int MINUTOS_BLOQUEO = 15;      // RN-02
    static final int EDAD_MINIMA_REGISTRO = 14;
    static final int TAMANO_PAGINA = 10;        // REQ-03.3
    static final String ROL_CLIENTE = "CLIENTE";
    static final String ROL_ADMINISTRADOR = "ADMINISTRADOR";

    private final UsuarioRepository usuarios;
    private final PerfilRepository perfiles;
    private final RolRepository roles;
    private final PasswordEncoder encoder;
    private final AuditoriaService auditoria;

    public UsuarioService(UsuarioRepository usuarios, PerfilRepository perfiles, RolRepository roles,
                          PasswordEncoder encoder, AuditoriaService auditoria) {
        this.usuarios = usuarios;
        this.perfiles = perfiles;
        this.roles = roles;
        this.encoder = encoder;
        this.auditoria = auditoria;
    }

    // -----------------------------------------------------------------
    // HU-01: inicio de sesión
    // -----------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String correo) {
        Usuario u = usuarios.findByCorreoIgnoreCase(correo.trim())
                .orElseThrow(() -> new UsernameNotFoundException("Correo o contraseña incorrectos"));
        return User.withUsername(u.getCorreo())
                .password(u.getContrasena())
                .roles(u.getRol().getNombre())
                .disabled(!u.isActivo())                 // RN-03
                .accountLocked(u.estaBloqueado())        // RN-02
                .build();
    }

    /** RN-02: suma un intento fallido y bloquea la cuenta 15 minutos al quinto. */
    @Transactional
    public void registrarIntentoFallido(String correo) {
        usuarios.findByCorreoIgnoreCase(correo == null ? "" : correo.trim()).ifPresentOrElse(u -> {
            if (!u.isActivo() || u.estaBloqueado()) {
                return;
            }
            u.setIntentosFallidos(u.getIntentosFallidos() + 1);
            if (u.getIntentosFallidos() >= MAX_INTENTOS) {
                u.setIntentosFallidos(0);
                u.setBloqueadoHasta(LocalDateTime.now().plusMinutes(MINUTOS_BLOQUEO));
                auditoria.registrarPara(u, "CUENTA_BLOQUEADA", "usuario", u.getId(),
                        MAX_INTENTOS + " intentos fallidos seguidos");
            } else {
                auditoria.registrarPara(u, "LOGIN_FALLIDO", "usuario", u.getId(),
                        "Intento " + u.getIntentosFallidos() + " de " + MAX_INTENTOS);
            }
        }, () -> auditoria.registrarComo(correo, "LOGIN_FALLIDO", null, null, "Correo no registrado"));
    }

    @Transactional
    public void registrarIngreso(String correo) {
        usuarios.findByCorreoIgnoreCase(correo).ifPresent(u -> {
            u.setIntentosFallidos(0);
            u.setBloqueadoHasta(null);
            auditoria.registrarPara(u, "LOGIN", "usuario", u.getId(), null);
        });
    }

    @Transactional(readOnly = true)
    public boolean estaBloqueado(String correo) {
        return correo != null && usuarios.findByCorreoIgnoreCase(correo.trim()).map(Usuario::estaBloqueado).orElse(false);
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorCorreo(String correo) {
        return usuarios.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> new ReglaNegocioException("El usuario no existe"));
    }

    // -----------------------------------------------------------------
    // HU-02: registro público de clientes
    // -----------------------------------------------------------------

    /** RN-05: el registro público siempre crea un Cliente. RN-06: usuario y perfil en una transacción. */
    @Transactional
    public Usuario registrarCliente(RegistroForm form) {
        Rol cliente = roles.findByNombre(ROL_CLIENTE)
                .orElseThrow(() -> new IllegalStateException("Falta el rol CLIENTE en la tabla rol"));
        Usuario u = crear(form, cliente);
        auditoria.registrarPara(u, "REGISTRO_CLIENTE", "usuario", u.getId(), null);
        return u;
    }

    // -----------------------------------------------------------------
    // HU-03: gestión de usuarios por el Administrador
    // -----------------------------------------------------------------

    @Transactional
    public Usuario crearUsuario(UsuarioForm form) {
        Rol rol = roles.findById(form.getIdRol())
                .orElseThrow(() -> new ReglaNegocioException("idRol", "El rol no existe"));
        Usuario u = crear(form, rol);
        auditoria.registrar("CREAR_USUARIO", "usuario", u.getId(), u.getCorreo() + " con rol " + rol.getNombre());
        return u;
    }

    @Transactional(readOnly = true)
    public Page<Usuario> listar(Integer idRol, Boolean activo, int pagina) {
        return usuarios.buscar(idRol, activo, PageRequest.of(Math.max(pagina, 0), TAMANO_PAGINA));
    }

    @Transactional(readOnly = true)
    public List<Rol> roles() {
        return roles.findAllByOrderByIdAsc();
    }

    /** RN-07: no se borra, se desactiva. RN-08 y RN-09 protegen al Administrador. */
    @Transactional
    public void cambiarEstado(Integer idUsuario, boolean activar, String correoAdministrador) {
        Usuario u = usuarios.findById(idUsuario)
                .orElseThrow(() -> new ReglaNegocioException("El usuario no existe"));
        if (!activar) {
            if (u.getCorreo().equalsIgnoreCase(correoAdministrador)) {
                throw new ReglaNegocioException("No puedes desactivar tu propia cuenta");
            }
            if (ROL_ADMINISTRADOR.equals(u.getRol().getNombre()) && u.isActivo()
                    && usuarios.countByRolNombreAndActivoTrue(ROL_ADMINISTRADOR) <= 1) {
                throw new ReglaNegocioException("Debe quedar al menos un Administrador activo");
            }
        }
        u.setActivo(activar);
        if (activar) {
            u.setIntentosFallidos(0);
            u.setBloqueadoHasta(null);
        }
        auditoria.registrar(activar ? "ACTIVAR_USUARIO" : "DESACTIVAR_USUARIO", "usuario", u.getId(), u.getCorreo());
    }

    // -----------------------------------------------------------------

    private Usuario crear(RegistroForm form, Rol rol) {
        if (!form.getContrasena().equals(form.getConfirmacion())) {
            throw new ReglaNegocioException("confirmacion", "Las contraseñas no coinciden");
        }
        if (Period.between(form.getFechaNacimiento(), LocalDate.now()).getYears() < EDAD_MINIMA_REGISTRO) {
            throw new ReglaNegocioException("fechaNacimiento",
                    "Debes tener al menos " + EDAD_MINIMA_REGISTRO + " años para registrarte");
        }
        String correo = form.getCorreo().trim().toLowerCase();
        if (usuarios.existsByCorreoIgnoreCase(correo)) {
            throw new ReglaNegocioException("correo", "Este correo ya está registrado");
        }
        if (perfiles.existsByDocumento(form.getDocumento())) {
            throw new ReglaNegocioException("documento", "Este documento ya está registrado");
        }
        Usuario u = new Usuario();
        u.setNombre(form.getNombre().trim());
        u.setCorreo(correo);
        u.setContrasena(encoder.encode(form.getContrasena()));   // REQ-02.3
        u.setRol(rol);
        usuarios.save(u);
        Perfil p = new Perfil();                                  // RN-06: misma transacción
        p.setUsuario(u);
        p.setDocumento(form.getDocumento());
        p.setTelefono(form.getTelefono());
        p.setFechaNacimiento(form.getFechaNacimiento());
        perfiles.save(p);
        return u;
    }
}
