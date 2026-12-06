package com.superinter.soporte;

import static java.nio.charset.StandardCharsets.UTF_8;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.SQLException;

import javax.sql.DataSource;

import com.superinter.usuario.domain.Rol;
import com.superinter.usuario.domain.Usuario;
import com.superinter.usuario.repository.UsuarioRepository;
import com.superinter.usuario.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Base de las pruebas de integración de la API: levanta la aplicación completa, envía
 * peticiones HTTP reales y limpia los datos de prueba antes y después de cada prueba.
 *
 * <p>Los tokens los emite el mismo {@link TokenService} de la aplicación, así que Spring
 * Security los valida igual que los de un inicio de sesión.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public abstract class PruebaApi {

    protected static final int ID_INEXISTENTE = 999_999;

    private final HttpClient cliente = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NORMAL)
            .build();

    @Value("${local.server.port}")
    private int puerto;

    @Autowired
    protected DataSource dataSource;

    @Autowired
    private JsonMapper jsonMapper;

    @Autowired
    private TokenService tokenService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @BeforeEach
    void limpiarAntes() throws SQLException {
        DatosDePrueba.eliminar(dataSource);
    }

    @AfterEach
    void limpiarDespues() throws SQLException {
        DatosDePrueba.eliminar(dataSource);
    }

    /** Guarda un usuario test- con el rol indicado. El registro público solo crea cajeros. */
    protected Usuario crearUsuario(Rol rol) {
        return usuarioRepository.guardar(DatosDePrueba.usuario(rol));
    }

    protected String tokenDe(Usuario usuario) {
        return tokenService.generar(usuario);
    }

    /** Token de un usuario nuevo, guardado en la base de datos, con el rol indicado. */
    protected String tokenDe(Rol rol) {
        return tokenDe(crearUsuario(rol));
    }

    /**
     * Envía una petición con un cuerpo JSON opcional.
     *
     * @param json  {@code null} para no enviar cuerpo
     * @param token {@code null} para enviar la petición sin autenticar
     */
    protected HttpResponse<String> enviar(String metodo, String ruta, String json, String token)
            throws IOException, InterruptedException {
        HttpRequest.Builder peticion = HttpRequest.newBuilder(URI.create("http://localhost:" + puerto + ruta));
        if (json == null) {
            peticion.method(metodo, HttpRequest.BodyPublishers.noBody());
        } else {
            peticion.header("Content-Type", "application/json")
                    .method(metodo, HttpRequest.BodyPublishers.ofString(json, UTF_8));
        }
        if (token != null) {
            peticion.header("Authorization", "Bearer " + token);
        }
        return cliente.send(peticion.build(), HttpResponse.BodyHandlers.ofString(UTF_8));
    }

    protected HttpResponse<String> get(String ruta, String token) throws IOException, InterruptedException {
        return enviar("GET", ruta, null, token);
    }

    protected HttpResponse<String> post(String ruta, String json, String token)
            throws IOException, InterruptedException {
        return enviar("POST", ruta, json, token);
    }

    protected JsonNode json(HttpResponse<String> respuesta) {
        return jsonMapper.readTree(respuesta.body());
    }
}
