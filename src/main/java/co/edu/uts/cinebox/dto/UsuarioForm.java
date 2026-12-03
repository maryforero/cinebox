package co.edu.uts.cinebox.dto;

import jakarta.validation.constraints.NotNull;

/** Formulario del Administrador para crear usuarios del personal (HU-03): igual al registro más el rol. */
public class UsuarioForm extends RegistroForm {

    @NotNull(message = "Selecciona un rol")
    private Integer idRol;

    public UsuarioForm() {
        // El Administrador crea la cuenta en nombre de la persona: el consentimiento se firma en papel.
        setAceptaDatos(true);
    }

    public Integer getIdRol() { return idRol; }
    public void setIdRol(Integer idRol) { this.idRol = idRol; }
}
