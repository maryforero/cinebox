package co.edu.uts.cinebox.controlador;

import org.springframework.validation.BindingResult;

import co.edu.uts.cinebox.servicio.ReglaNegocioException;

/** Pasa el error de una regla de negocio al formulario, junto al campo que corresponde. */
final class Formularios {

    private Formularios() {
    }

    static void rechazar(BindingResult errores, ReglaNegocioException e) {
        if (e.getCampo() != null) {
            errores.rejectValue(e.getCampo(), "regla", e.getMessage());
        } else {
            errores.reject("regla", e.getMessage());
        }
    }
}
