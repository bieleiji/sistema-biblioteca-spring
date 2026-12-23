package com.example.sistemabibliotecaspring.integration.usuario;

import com.example.sistemabibliotecaspring.dto.usuarioDTO.request.SalvarUsuarioRequest;
import com.example.sistemabibliotecaspring.model.Role;
import com.example.sistemabibliotecaspring.model.Usuario;
import com.example.sistemabibliotecaspring.repository.UsuariosRepository;
import com.example.sistemabibliotecaspring.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class CadastroUsuarioIT {
    @Autowired
    MockMvc mockMvc;

    @Autowired
    TokenService tokenService;

    @Autowired
    UsuariosRepository usuariosRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    private static final String NOME = "Nome Teste";
    private static final String SENHA = "senha";
    private static final String EMAIL = "teste@example.com";
    private static final String EMAIL_1 = "teste1@example.com";

    private String jsonUsuario(SalvarUsuarioRequest usuario) {
        return """
               {
                    "nome":"%s",
                    "senha":"%s",
                    "email":"%s",
                    "role":"%s"
               }
               """.formatted(
                        usuario.getNome(),
                        usuario.getSenha(),
                        usuario.getEmail(),
                        usuario.getRole().name()
        );
    }

    @AfterEach
    void cleanUp() {
        usuariosRepository.deleteAll();
    }

    @Test
    void adminNaoAutenticadoTentaCriarOutroAdminDeveRetornar403() throws Exception {
        mockMvc.perform(
                post("/usuarios/criar_conta")
                        .content(jsonUsuario
                                (
                                    new SalvarUsuarioRequest(
                                            NOME,
                                            SENHA,
                                            EMAIL,
                                            Role.ADMIN
                                    )
                                )
                        )
                        .contentType(MediaType.APPLICATION_JSON)
        ).andExpect(status().isForbidden());
    }

    @Test
    void usuarioAutenticadoTentaCriarAdminDeveRetornar403() throws Exception {
        Usuario usuario = new Usuario(NOME, EMAIL, passwordEncoder.encode(SENHA), Role.USUARIO);
        usuariosRepository.save(usuario);

        mockMvc.perform(
                post("/usuarios/criar_conta")
                        .header("Authorization", "Bearer " + tokenService.gerarToken(usuario))
                        .content(jsonUsuario
                                (
                                        new SalvarUsuarioRequest(
                                                NOME,
                                                SENHA,
                                                EMAIL_1,
                                                Role.ADMIN
                                        )
                                )
                        )
                        .contentType(MediaType.APPLICATION_JSON)
        ).andExpect(status().isForbidden());

        assertTrue(usuariosRepository.findByEmail(EMAIL_1).isEmpty());
    }

    @Test
    void adminAutenticadoCriaOutroAdminDeveRetornar201() throws Exception {
        Usuario admin = new Usuario(NOME, EMAIL, passwordEncoder.encode(SENHA), Role.ADMIN);
        usuariosRepository.save(admin);

        mockMvc.perform(post("/usuarios/criar_conta")
                .header("Authorization", "Bearer " + tokenService.gerarToken(admin))
                .content(jsonUsuario
                        (
                                new SalvarUsuarioRequest(
                                        NOME,
                                        SENHA,
                                        EMAIL_1,
                                        Role.ADMIN
                                )
                        )
                )
                .contentType(MediaType.APPLICATION_JSON)
        )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.Usuario.role").value("ADMIN"));

        assertEquals(Role.ADMIN, usuariosRepository.findByEmail(EMAIL_1).orElseThrow().getRole());
    }
}
