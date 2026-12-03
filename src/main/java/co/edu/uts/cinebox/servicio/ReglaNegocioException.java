package co.edu.uts.cinebox.servicio;

/**
 * Error de una regla de negocio. Si trae el nombre del campo, el controlador
 * muestra el mensaje junto a ese campo del formulario.
 */
public class ReglaNegocioException extends RuntimeException {

    private final String campo;

    public ReglaNegocioException(String mensaje) {
        this(null, mensaje);
    }

    public ReglaNegocioException(String campo, String mensaje) {
        super(mensaje);
        this.campo = campo;
    }

    public String getCampo() {
        return campo;
    }
}
