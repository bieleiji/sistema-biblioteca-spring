package com.example.sistemabibliotecaspring.integration.configuration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import java.util.Date;
import java.util.Optional;

import com.example.sistemabibliotecaspring.exception.RecursoNaoEncontradoException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import com.example.sistemabibliotecaspring.model.Role;
import com.example.sistemabibliotecaspring.model.Usuario;
import com.example.sistemabibliotecaspring.repository.UsuariosRepository;
import com.example.sistemabibliotecaspring.service.TokenService;

import io.jsonwebtoken.Jwts;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles ("test")
public class SegurancaJwtIT {

    @Autowired
    MockMvc mockMvc;

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenService tokenService;


    @Value ("${jwt.secret-code}") String secret;

    private final String EMAIL = "email@example.com";
    private final String SENHA = "senha";

    private void adicionarUsuarioTeste(Role role) {
        usuariosRepository.save(
                new Usuario(
                        "Usuario Teste",
                        EMAIL,
                        passwordEncoder.encode(SENHA),
                        role
                )
        );
    }

    private String getCorpoJSONLogin() {
        return """
        {
            "email":"%s",
            "senha":"%s"
        }
        """.formatted(EMAIL, SENHA);
    }

    @BeforeEach
    void setUp() {
        usuariosRepository.deleteAll();

        adicionarUsuarioTeste(Role.USUARIO);
    }

    private String getTokenUsuarioTeste(TokenService tokenService) {
        Optional<Usuario> usuario = usuariosRepository.findByEmail(EMAIL);
        if(usuario.isPresent()) return tokenService.gerarToken(usuario.get());
        else throw new RecursoNaoEncontradoException("Usuário não encontrado");
    }

    private TokenService getTokenServiceExpirado() {
        return new TokenService(secret) {
            @Override
            public String gerarToken(Usuario usuario) {
                return Jwts.builder()
                        .subject(usuario.getEmail())
                        .claim("Role", usuario.getRole().toString())
                        .issuedAt(new Date(System.currentTimeMillis() - 86400000)) // 1 dia atrás
                        .expiration(new Date(System.currentTimeMillis() - 3600000)) // 1 hora atrás
                        .signWith(secretKey)
                        .compact();
            }
        };
    }

    @Test
    void semTokenDeveRetornar401() throws Exception {
        mockMvc.perform(get("/livros"))
                .andExpect(status().isUnauthorized());
    }
    
    @Test
    void assinaturaInvalidaDeveRetornar401() throws Exception {
        TokenService tokenServiceChaveInvalida = new TokenService("chave-secreta-inválida-com-mais-32-chars");
        
        String tokenInvalido = getTokenUsuarioTeste(tokenServiceChaveInvalida);
        
        mockMvc.perform(get("/livros")
                .header("Authorization", "Bearer " + tokenInvalido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenExpiradoDeveRetornar401() throws Exception {
        TokenService tokenServiceTokenExpirado = getTokenServiceExpirado();

        String tokenExpirado = getTokenUsuarioTeste(tokenServiceTokenExpirado);

        mockMvc.perform(get("/livros")
                .header("Authorization", "Bearer " + tokenExpirado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenValidoUsuarioExcluido401() throws Exception {
        String tokenUsuarioExcluido = getTokenUsuarioTeste(tokenService);
        usuariosRepository.deleteAll();

        mockMvc.perform(get("/livros")
                .header("Authorization", "Bearer " + tokenUsuarioExcluido))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenSemAssinaturaDeveRetornar401() throws Exception {
        TokenService tokenServiceSemAssinatura = new TokenService(secret) {
            @Override
            public String gerarToken(Usuario usuario) {
                return Jwts.builder()
                        .subject(usuario.getEmail())
                        .claim("Role", usuario.getRole().toString())
                        .issuedAt(new Date())
                        .expiration(new Date(System.currentTimeMillis() + 86400000))
                        .compact();
            }
        };
        String tokenNaoAssinado = getTokenUsuarioTeste(tokenServiceSemAssinatura);

        mockMvc.perform(get("/livros")
                .header("Authorization", "Bearer " + tokenNaoAssinado))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenMalformadoContentTypeValidoDeveRetornar401() throws Exception {
        mockMvc.perform(get("/livros/1")
                        .header("Authorization", "Bearer " + "abc"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().string("Token inválido"))
                .andExpect(content().contentTypeCompatibleWith("text/plain;charset=UTF-8"))
                .andExpect(content().encoding("UTF-8"));
    }

    @Test
    void usuarioNaoAutorizadoDeveRetornar403() throws Exception {
        mockMvc.perform(get("/usuarios/listar")
                .header("Authorization", "Bearer " + getTokenUsuarioTeste(tokenService)))
                .andExpect(status().isForbidden());
    }

    @Test
    void tokenInvalidoEmRotaPublicaDeveRetornar200() throws Exception {
        mockMvc.perform(post("/usuarios/login")
                .header("Authorization", "Bearer " + "abc")
                        .content(getCorpoJSONLogin()).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void tokenExpiradoEmRotaPublicaDeveRetornar200() throws Exception {
        TokenService tokenServiceExpirado = getTokenServiceExpirado();

        String tokenExpirado = getTokenUsuarioTeste(tokenServiceExpirado);

        mockMvc.perform(post("/usuarios/login")
                        .header("Authorization", "Bearer " + tokenExpirado)
                        .content(getCorpoJSONLogin()).contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk());
    }

    @Test
    void usuarioAdminAutorizadoDeveRetornar200() throws Exception {
        usuariosRepository.deleteAll();
        adicionarUsuarioTeste(Role.ADMIN);

        mockMvc.perform(get("/usuarios/listar")
                        .header("Authorization", "Bearer " + getTokenUsuarioTeste(tokenService)))
                .andExpect(status().isOk());
    }

    @Test
    void tokenValidoDeveRetornar200() throws Exception {
        mockMvc.perform(get("/livros")
    .header("Authorization", "Bearer " + getTokenUsuarioTeste(tokenService)))
    .andExpect(status().isOk());
    }
}
