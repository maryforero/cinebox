package co.edu.uts.cinebox.config;

import java.io.IOException;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;
import org.springframework.security.web.authentication.AuthenticationSuccessHandler;

import co.edu.uts.cinebox.controlador.InicioController;
import co.edu.uts.cinebox.servicio.AuditoriaService;
import co.edu.uts.cinebox.servicio.UsuarioService;
import jakarta.servlet.ServletException;

/**
 * HU-01 y HU-04: inicio de sesión con la tabla usuario, contraseñas BCrypt,
 * bloqueo por intentos fallidos y autorización por rol en el servidor (RN-10).
 */
@Configuration
public class SecurityConfig {

    @Bean
    static PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, UsuarioService usuarios, AuditoriaService auditoria) throws Exception {
        http
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/", "/login", "/registro", "/403", "/error",
                        "/css/**", "/js/**", "/img/**", "/peliculas/*/poster",
                        "/graphql", "/graphiql", "/graphiql/**", "/movil", "/movil/**").permitAll()
                .requestMatchers("/admin/**", "/panel/admin").hasRole("ADMINISTRADOR")
                .requestMatchers("/cartelera/peliculas/**", "/cartelera/funciones/**", "/panel/cartelera").hasRole("PROGRAMADOR")
                .requestMatchers("/taquilla/**", "/panel/taquilla").hasRole("TAQUILLERO")
                .requestMatchers("/reservas/**").hasRole("CLIENTE")
                .requestMatchers("/confiteria/**", "/panel/confiteria").hasRole("CONFITERIA")
                .requestMatchers("/gerencia/**", "/panel/gerencia").hasRole("GERENTE")
                .requestMatchers("/panel/cliente").hasRole("CLIENTE")
                .requestMatchers("/salas/**").hasAnyRole("ADMINISTRADOR", "PROGRAMADOR", "TAQUILLERO", "GERENTE")
                .anyRequest().authenticated())
            .formLogin(form -> form
                .loginPage("/login")
                .usernameParameter("correo")
                .passwordParameter("contrasena")
                .successHandler(alIngresar(usuarios))
                .failureHandler(alFallar(usuarios))
                .permitAll())
            .logout(logout -> logout
                .logoutUrl("/logout")
                .addLogoutHandler((req, res, auth) -> {
                    if (auth != null) {
                        auditoria.registrarComo(auth.getName(), "LOGOUT", "usuario", null, null);
                    }
                })
                .logoutSuccessUrl("/login?salida"))
            .exceptionHandling(ex -> ex.accessDeniedHandler(accesoDenegado(auditoria)))
            // La API GraphQL recibe peticiones de otras aplicaciones, que no tienen el token CSRF del formulario
            .csrf(csrf -> csrf.ignoringRequestMatchers("/graphql"));
        return http.build();
    }

    /** REQ-01.1: al entrar se reinician los intentos y se va al panel del rol. */
    private AuthenticationSuccessHandler alIngresar(UsuarioService usuarios) {
        return (request, response, auth) -> {
            usuarios.registrarIngreso(auth.getName());
            // Directo al panel del rol, sin pasar por /panel (ahorra una consulta a Clever Cloud)
            response.sendRedirect(request.getContextPath() + InicioController.rutaPanel(auth));
        };
    }

    /** REQ-01.2 y REQ-01.3: mensaje sin indicar qué dato falló, y bloqueo al quinto intento. */
    private AuthenticationFailureHandler alFallar(UsuarioService usuarios) {
        return (request, response, ex) -> {
            String correo = request.getParameter("correo");
            String motivo;
            if (ex instanceof LockedException) {
                motivo = "bloqueada";
            } else if (ex instanceof DisabledException) {
                motivo = "inactiva";
            } else {
                usuarios.registrarIntentoFallido(correo);
                motivo = usuarios.estaBloqueado(correo) ? "bloqueada" : "credenciales";
            }
            response.sendRedirect(request.getContextPath() + "/login?error=" + motivo);
        };
    }

    /** REQ-04.2: una ruta no permitida responde con la página 403 y queda en la auditoría. */
    private AccessDeniedHandler accesoDenegado(AuditoriaService auditoria) {
        return (request, response, ex) -> {
            auditoria.registrar("ACCESO_DENEGADO", null, null, request.getMethod() + " " + request.getRequestURI());
            response.setStatus(403);
            try {
                request.getRequestDispatcher("/403").forward(request, response);
            } catch (ServletException e) {
                throw new IOException(e);
            }
        };
    }
}
