package com.example.sistemabibliotecaspring.integration.emprestimo;

import com.example.sistemabibliotecaspring.dto.emprestimoDTO.request.EmprestimoRequest;
import com.example.sistemabibliotecaspring.exception.RecursoNaoEncontradoException;
import com.example.sistemabibliotecaspring.model.Emprestimo;
import com.example.sistemabibliotecaspring.model.Livro;
import com.example.sistemabibliotecaspring.model.Role;
import com.example.sistemabibliotecaspring.model.Usuario;
import com.example.sistemabibliotecaspring.repository.EmprestimosRepository;
import com.example.sistemabibliotecaspring.repository.LivrosRepository;
import com.example.sistemabibliotecaspring.repository.UsuariosRepository;
import com.example.sistemabibliotecaspring.service.EmprestimosService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.jpa.repository.support.SimpleJpaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@SpringBootTest
@ActiveProfiles("test")
public class EmprestimoTransacaoFluxoIT {
    private static class FalhaSimuladaException extends RuntimeException {
        FalhaSimuladaException(String message) {
            super(message);
        }
    }

    @Autowired
    EmprestimosService emprestimosService;

    @Autowired
    LivrosRepository livrosRepository;

    @Autowired
    UsuariosRepository usuariosRepository;

    @Autowired
    PasswordEncoder passwordEncoder;

    @PersistenceContext
    EntityManager entityManager;

    @Autowired
    PlatformTransactionManager transactionManager;

    @MockitoSpyBean
    EmprestimosRepository emprestimosRepository;

    private final String EMAIL = "mock@teste.com";
    private final String NOME_LIVRO = "Livro Teste";

    @BeforeEach
    void setUp() {
        usuariosRepository.save(
                new Usuario(
                        "Carlinhos",
                        EMAIL,
                        passwordEncoder.encode("senha"),
                        Role.USUARIO)
        );
        livrosRepository.save(new Livro(NOME_LIVRO, false));
    }

    @AfterEach
    void cleanUp() {
        emprestimosRepository.deleteAll();
        usuariosRepository.deleteAll();
        livrosRepository.deleteAll();
    }

    private Livro getLivro() {
        return livrosRepository.findByNomeContainingIgnoreCase(NOME_LIVRO)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Livro não encontrado"));
    }

    @Test
    void transacaoPelaMetadeDeveRetroceder() {
        Authentication authentication = mock(Authentication.class);

        when(authentication.getName()).thenReturn(EMAIL);

        doAnswer(invocation -> {
            Emprestimo emprestimo = invocation.getArgument(0);
            SimpleJpaRepository<Emprestimo, Long> real =
                    new SimpleJpaRepository<>(Emprestimo.class, entityManager);

            new TransactionTemplate(transactionManager)
                    .execute(_ -> real.save(emprestimo));

            throw new FalhaSimuladaException("transação interrompida");
        }).when(emprestimosRepository).save(any(Emprestimo.class));

        assertThrows(FalhaSimuladaException.class,
                () -> emprestimosService.emprestarLivro(authentication, new EmprestimoRequest(getLivro().getId())));

        assertEquals(0, emprestimosRepository.count());
        assertFalse(getLivro().isEmprestado());
    }
}
