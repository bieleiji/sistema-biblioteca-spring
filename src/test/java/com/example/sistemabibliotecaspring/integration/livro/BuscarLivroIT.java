package com.example.sistemabibliotecaspring.integration.livro;

import com.example.sistemabibliotecaspring.exception.RecursoNaoEncontradoException;
import com.example.sistemabibliotecaspring.model.Livro;
import com.example.sistemabibliotecaspring.model.Role;
import com.example.sistemabibliotecaspring.model.Usuario;
import com.example.sistemabibliotecaspring.repository.LivrosRepository;
import com.example.sistemabibliotecaspring.repository.UsuariosRepository;
import com.example.sistemabibliotecaspring.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class BuscarLivroIT {
    @Autowired
    MockMvc mockMvc;

    @Autowired
    LivrosRepository livrosRepository;

    @Autowired
    UsuariosRepository usuariosRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    TokenService tokenService;

    private static final String EMAIL = "test@example.com";
    private static final String NOME_LIVRO_1 = "As Tranças de um Careca";
    private static final String NOME_LIVRO_2 = "As 8 Horas em que Não Existo";
    private static final String NOME_LIVRO_3 = "Bimbimbambam";

    @BeforeEach
    void setUp() {
        List<Livro> livros = List.of(
                new Livro(NOME_LIVRO_1),
                new Livro(NOME_LIVRO_2),
                new Livro(NOME_LIVRO_3)
        );
        livrosRepository.saveAll(livros);

        usuariosRepository.save(new Usuario(
                "Carlinhos",
                EMAIL,
                passwordEncoder.encode("senha"),
                Role.USUARIO
        ));
    }

    @AfterEach
    void cleanUp() {
        usuariosRepository.deleteAll();
        livrosRepository.deleteAll();
    }

    private Usuario getUsuario() {
        return usuariosRepository.findByEmail(EMAIL)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuario não encontrado"));
    }

    private Livro getLivro(String titulo) {
        return livrosRepository.findByNomeContainingIgnoreCase(titulo)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro não encontrado"));
    }

    @Test
    void filtroPorTituloDeveRetornarSomenteCorrespondentesIgnorandoCaixa() throws Exception {
        mockMvc.perform(get("/livros")
                        .param("titulo", "aS")
                .header("Authorization", "Bearer " + tokenService.gerarToken(getUsuario()))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PageImpl.totalElements").value(2))
                .andExpect(jsonPath("$.PageImpl.content[*].nome",
                        containsInAnyOrder(NOME_LIVRO_1, NOME_LIVRO_2)
                ));
    }

    @Test
    void filtroPorEstadoEmprestimoTrueDeveRetornarSomenteCorrespondentes() throws Exception {
        Livro livro1 = getLivro(NOME_LIVRO_1);
        Livro livro2 = getLivro(NOME_LIVRO_3);

        livro1.setEmprestado(true);
        livro2.setEmprestado(true);

        livrosRepository.saveAll(List.of(livro1, livro2));

        mockMvc.perform(get("/livros")
                .param("ehEmprestado", "true")
                .header("Authorization", "Bearer " + tokenService.gerarToken(getUsuario()))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PageImpl.totalElements").value(2))
                .andExpect(jsonPath("$.PageImpl.content[*].nome",
                        containsInAnyOrder(NOME_LIVRO_1, NOME_LIVRO_3)));
    }

    @Test
    void filtroPorEstadoEmprestimoFalseDeveRetornarSomenteCorrespondentes() throws Exception {
        Livro livro = getLivro(NOME_LIVRO_1);

        livro.setEmprestado(true);

        livrosRepository.save(livro);

        mockMvc.perform(get("/livros")
                .param("ehEmprestado", "false")
                .header("Authorization", "Bearer " + tokenService.gerarToken(getUsuario()))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PageImpl.totalElements").value(2))
                .andExpect(jsonPath("$.PageImpl.content[*].nome",
                        containsInAnyOrder(NOME_LIVRO_2, NOME_LIVRO_3)));
    }

    @Test
    void filtroPorTituloEEstadoEmprestimoTrueDeveRetornarSomenteCorrespondentes() throws Exception {
        Livro livro1 = getLivro(NOME_LIVRO_1);
        Livro livro3 = getLivro(NOME_LIVRO_3);

        livro1.setEmprestado(true);
        livro3.setEmprestado(true);

        livrosRepository.saveAll(List.of(livro1, livro3));

        mockMvc.perform(get("/livros")
                .param("titulo", "aS")
                .param("ehEmprestado", "true")
                .header("Authorization", "Bearer " + tokenService.gerarToken(getUsuario()))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PageImpl.totalElements").value(1))
                .andExpect(jsonPath("$.PageImpl.content[0].nome").value(NOME_LIVRO_1));
    }

    @Test
    void filtroPorTituloEEstadoEmprestimoFalseDeveRetornarSomenteCorrespondentes() throws Exception {
        Livro livro2 = getLivro(NOME_LIVRO_2);

        livro2.setEmprestado(true);

        livrosRepository.save(livro2);

        mockMvc.perform(get("/livros")
                .param("titulo", "aS")
                .param("ehEmprestado", "false")
                .header("Authorization", "Bearer " + tokenService.gerarToken(getUsuario()))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PageImpl.totalElements").value(1))
                .andExpect(jsonPath("$.PageImpl.content[0].nome").value(NOME_LIVRO_1));
    }

    private ResultActions performGetLivrosWithPageAndSizeParamsAndDoTests(Integer page, Integer size, String... titulos) throws Exception {
        return mockMvc.perform(get("/livros")
                .param("page", page.toString())
                .param("size", size.toString())
                .header("Authorization", "Bearer " + tokenService.gerarToken(getUsuario()))
        )
                 .andExpect(status().isOk())
                 .andExpect(jsonPath("$.PageImpl.numberOfElements").value(titulos.length))
                 .andExpect(jsonPath("$.PageImpl.content[*].nome",
                         containsInAnyOrder(titulos)));
    }

    @Test
    void paginacaoDeDadosDeveRetornarTodosEmPaginasDiferentes() throws Exception {
        int size = 2;
        long totalElements = livrosRepository.count();
        long totalPages = Math.ceilDiv(totalElements, size);

        ResultActions resultActions =
                performGetLivrosWithPageAndSizeParamsAndDoTests(0, size, NOME_LIVRO_1, NOME_LIVRO_2);

        resultActions
                .andExpect(jsonPath("$.PageImpl.totalPages").value(totalPages))
                .andExpect(jsonPath("$.PageImpl.totalElements").value(totalElements));

        performGetLivrosWithPageAndSizeParamsAndDoTests(1, size, NOME_LIVRO_3);

    }

    @Test
    void filtroSemRetornoDeveRetornarVazio() throws Exception {
        mockMvc.perform(get("/livros")
                .param("titulo", "@")
                .header("Authorization", "Bearer " + tokenService.gerarToken(getUsuario()))
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PageImpl.totalElements").value(0))
                .andExpect(jsonPath("$.PageImpl.empty").value(true));
    }
}
