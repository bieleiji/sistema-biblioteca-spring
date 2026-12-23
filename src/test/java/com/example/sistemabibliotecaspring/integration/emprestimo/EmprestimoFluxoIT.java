package com.example.sistemabibliotecaspring.integration.emprestimo;

import com.example.sistemabibliotecaspring.exception.RecursoNaoEncontradoException;
import com.example.sistemabibliotecaspring.model.Emprestimo;
import com.example.sistemabibliotecaspring.model.Livro;
import com.example.sistemabibliotecaspring.model.Role;
import com.example.sistemabibliotecaspring.model.Usuario;
import com.example.sistemabibliotecaspring.repository.EmprestimosRepository;
import com.example.sistemabibliotecaspring.repository.LivrosRepository;
import com.example.sistemabibliotecaspring.repository.UsuariosRepository;
import com.example.sistemabibliotecaspring.service.TokenService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;
import java.time.Month;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public class EmprestimoFluxoIT {
    @Autowired
    MockMvc mockMvc;

    @Autowired
    EmprestimosRepository emprestimosRepository;

    @Autowired
    LivrosRepository livrosRepository;

    @Autowired
    UsuariosRepository usuariosRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @Autowired
    TokenService tokenService;

    private static final String EMAIL = "teste@example.com";
    private static final String NOME_LIVRO = "Livro Teste";

    private void mockarUsuario() {
        Usuario usuario = new Usuario(
                "Carlinhos",
                EMAIL,
                passwordEncoder.encode("senha"),
                Role.USUARIO
        );

        usuariosRepository.save(usuario);
    }

    private Livro mockarLivro(boolean ehEmprestado) {
        Livro livro = new Livro(NOME_LIVRO, ehEmprestado);

        return livrosRepository.save(livro);
    }

    @BeforeEach
    void setUp() {
        mockarUsuario();
    }

    @AfterEach
    void cleanUp() {
        emprestimosRepository.deleteAll();
        usuariosRepository.deleteAll();
        livrosRepository.deleteAll();
    }

    private Usuario getUsuarioTeste() {
        return usuariosRepository.findByEmail(EMAIL)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));
    }

    private Livro getLivroTeste() {
        return livrosRepository.findByNomeContainingIgnoreCase(NOME_LIVRO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro não encontrado"));
    }

    private Optional<Emprestimo> getEmprestimoTeste(boolean devolvido) {
        return emprestimosRepository.findEmprestimoByUsuarioAndLivroAndDevolvido(
                getUsuarioTeste(), getLivroTeste(), devolvido);
    }

    private String getTokenUsuarioTeste() {
        return tokenService.gerarToken(getUsuarioTeste());
    }

    private Emprestimo mockarEmprestimo() {

        return emprestimosRepository.save(
                new Emprestimo(
                        getUsuarioTeste(),
                        mockarLivro(true),
                        LocalDate.of(2026, Month.NOVEMBER, 19),
                        false
                )
        );
    }

    private String getJsonEmprestimo(long id) {
        return """
                        {
                        "id_livro": %d
                        }
                        """.formatted(id);
    }

    private void assertEstadoAposEmprestimo() {
        assertTrue(getLivroTeste().isEmprestado());
        assertTrue(getEmprestimoTeste(false).isPresent());
        assertEquals(1, emprestimosRepository.count());
    }

    private void performAndAssertEmprestar201(String token, Livro livro) throws Exception {
        mockMvc.perform(post("/emprestimos/emprestar")
                .header("Authorization", "Bearer " + token)
                .content(getJsonEmprestimo(livro.getId()))
                .contentType(MediaType.APPLICATION_JSON)
        ).andExpect(status().isCreated());

        assertEstadoAposEmprestimo();
    }

    private void performAndAssertEmprestar409(String token, Livro livro) throws Exception {
        mockMvc.perform(post("/emprestimos/emprestar")
                .header("Authorization", "Bearer " + token)
                .content(getJsonEmprestimo(livro.getId()))
                .contentType(MediaType.APPLICATION_JSON)
        ).andExpect(status().isConflict());

        assertEstadoAposEmprestimo();
    }

    private void performAndAssertDevolver200(String token, Livro livro) throws Exception {
        mockMvc.perform(post("/emprestimos/devolver")
                .header("Authorization", "Bearer " + token)
                .content(getJsonEmprestimo(livro.getId()))
                .contentType(MediaType.APPLICATION_JSON)
        ).andExpect(status().isOk());

        assertFalse(getLivroTeste().isEmprestado());
        assertTrue(getEmprestimoTeste(true).isPresent());
        assertEquals(1, emprestimosRepository.count());
    }

    @Test
    void emprestarLivroDeveRetornar201() throws Exception {
        String token = getTokenUsuarioTeste();
        Livro livro = mockarLivro(false);

        performAndAssertEmprestar201(token, livro);
    }

    @Test
    void emprestarLivroEmprestadoDeveRetornar409() throws Exception {
        String token = getTokenUsuarioTeste();
        Livro livro = mockarEmprestimo().getLivro();

        performAndAssertEmprestar409(token, livro);
    }

    @Test
    void devolverLivroDeveRetornar200() throws Exception {
        String token = getTokenUsuarioTeste();
        Livro livro = mockarEmprestimo().getLivro();

        performAndAssertDevolver200(token, livro);
    }

    @Test
    void fluxoCompletoEmprestimoDevolucao() throws Exception {
        String token = getTokenUsuarioTeste();
        mockarLivro(false);

        performAndAssertEmprestar201(token, getLivroTeste());
        performAndAssertEmprestar409(token, getLivroTeste());
        performAndAssertDevolver200(token, getLivroTeste());
    }
}
