package co.edu.uts.cinebox.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.graphql.execution.DataFetcherExceptionResolver;
import org.springframework.graphql.execution.DataFetcherExceptionResolverAdapter;
import org.springframework.graphql.execution.ErrorType;

import co.edu.uts.cinebox.controlador.CarteleraGraphqlController.NoAutenticadoException;
import co.edu.uts.cinebox.servicio.ReglaNegocioException;
import co.edu.uts.cinebox.servicio.ReservaService.AccesoDenegadoException;
import graphql.GraphQLError;
import graphql.GraphqlErrorBuilder;
import graphql.analysis.MaxQueryDepthInstrumentation;

/** HU-17: errores claros en la API y límite de anidación de las consultas. */
@Configuration
public class GraphqlConfig {

    /** RN-47: una consulta no puede tener más de 5 niveles de anidación. */
    @Bean
    MaxQueryDepthInstrumentation profundidadMaxima() {
        return new MaxQueryDepthInstrumentation(5);
    }

    /** REQ-17.3 y REQ-17.4: la API devuelve el mismo mensaje que la web en el arreglo errors. */
    @Bean
    DataFetcherExceptionResolver erroresCineBox() {
        return new DataFetcherExceptionResolverAdapter() {
            @Override
            protected GraphQLError resolveToSingleError(Throwable ex, graphql.schema.DataFetchingEnvironment entorno) {
                ErrorType tipo;
                if (ex instanceof NoAutenticadoException) {
                    tipo = ErrorType.UNAUTHORIZED;
                } else if (ex instanceof AccesoDenegadoException) {
                    tipo = ErrorType.FORBIDDEN;
                } else if (ex instanceof ReglaNegocioException) {
                    tipo = ErrorType.BAD_REQUEST;
                } else {
                    return null;
                }
                String mensaje = ex instanceof AccesoDenegadoException ? "No puedes manejar reservas de otro cliente" : ex.getMessage();
                return GraphqlErrorBuilder.newError(entorno).errorType(tipo).message(mensaje).build();
            }
        };
    }
}
