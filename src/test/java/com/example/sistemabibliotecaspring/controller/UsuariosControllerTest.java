package com.example.sistemabibliotecaspring.controller;

import com.example.sistemabibliotecaspring.configuration.JwtAuthenticatorFilter;
import com.example.sistemabibliotecaspring.dto.tokenDTO.TokenResponse;
import com.example.sistemabibliotecaspring.dto.usuarioDTO.request.AtualizarUsuarioRequest;
import com.example.sistemabibliotecaspring.dto.usuarioDTO.request.LogarUsuarioRequest;
import com.example.sistemabibliotecaspring.dto.usuarioDTO.request.SalvarUsuarioRequest;
import com.example.sistemabibliotecaspring.dto.usuarioDTO.response.AtualizarUsuarioResponse;
import com.example.sistemabibliotecaspring.dto.usuarioDTO.response.UsuarioResponse;
import com.example.sistemabibliotecaspring.exception.RecursoEmConflitoException;
import com.example.sistemabibliotecaspring.exception.RecursoNaoAutenticadoException;
import com.example.sistemabibliotecaspring.exception.RecursoNaoAutorizadoException;
import com.example.sistemabibliotecaspring.exception.RecursoNaoEncontradoException;
import com.example.sistemabibliotecaspring.model.Role;
import com.example.sistemabibliotecaspring.model.Usuario;
import com.example.sistemabibliotecaspring.repository.UsuariosRepository;
import com.example.sistemabibliotecaspring.service.UsuariosService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.ArrayList;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(UsuariosController.class)
@AutoConfigureMockMvc(addFilters = false)
public class UsuariosControllerTest {
    @Autowired
    public MockMvc mockMvc;

    @MockitoBean
    public UsuariosService usuariosService;

    @MockitoBean
    public UsuariosRepository usuariosRepository;

    @MockitoBean
    public JwtAuthenticatorFilter jwtAuthenticatorFilter;

    private static final String NOME = "Gabriel";
    private static final String SENHA = "1234";
    private static final String SENHA_CRIPTOGRAFADA = "1234Criptografado";
    private static final String EMAIL = "teste@gmail.com";
    private static final String TOKEN = "tokenTeste";
    private static final Role ROLE_USUARIO = Role.USUARIO;
    private static final Role ROLE_ADMIN = Role.ADMIN;


    /////////////////////////////////////////////////////////////////////////////////
    /// salvarUsuario()
    /////////////////////////////////////////////////////////////////////////////////

    @Test
    public void salvarUsuarioTestEmailRepetido() throws Exception {
        when(usuariosService.salvarUsuario(any(SalvarUsuarioRequest.class), any()))
                .thenThrow(new RecursoEmConflitoException("email já está sendo utilizado"));

        mockMvc.perform(
                        post("/usuarios/criar_conta")
                                .content("""
                                {
                                    "nome": "%s",
                                    "senha": "%s",
                                    "email": "%s"
                                }
                                """.formatted(NOME, SENHA, EMAIL))
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isConflict());
    }

    @Test
    public void salvarUsuarioTestUsuarioNaoEhAdmin() throws Exception {
        List<GrantedAuthority> authorities = List.of(new SimpleGrantedAuthority("ROLE_USUARIO"));

        when(usuariosService.salvarUsuario(any(SalvarUsuarioRequest.class), any()))
                .thenThrow(new RecursoNaoAutorizadoException("Apenas ADMINs podem definir outros ADMINs"));

        mockMvc.perform(
                        post("/usuarios/criar_conta")
                                .with(
                                        user("Gabriel")
                                                .authorities(authorities)
                                )
                                .content("""
                                {
                                    "nome": "%s",
                                    "senha": "%s",
                                    "email": "%s",
                                    "role": "%s"
                                }
                                """.formatted(NOME, SENHA, EMAIL, Role.ADMIN))
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isForbidden())
                .andExpect(authenticated().withAuthorities(authorities));
    }

    @Test
    public void salvarUsuarioTestSucesso() throws Exception {
        when(usuariosService.salvarUsuario(any(SalvarUsuarioRequest.class), any()))
                .thenReturn(ResponseEntity.status(HttpStatus.CREATED).body(new UsuarioResponse(new Usuario(NOME, EMAIL, SENHA_CRIPTOGRAFADA, ROLE_USUARIO))));


        mockMvc.perform(
                        post("/usuarios/criar_conta")
                                .content("""
                                {
                                    "nome": "%s",
                                    "senha": "%s",
                                    "email": "%s"
                                }
                                """.formatted(NOME, SENHA, EMAIL))
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.Usuario.nome").value(NOME))
                .andExpect(jsonPath("$.Usuario.email").value(EMAIL))
                .andExpect(jsonPath("$.Usuario.role").value(ROLE_USUARIO.name()));
    }

    /////////////////////////////////////////////////////////////////////////////////
    /// logar()
    /////////////////////////////////////////////////////////////////////////////////

    @Test
    public void logarTestUsuairoNaoEncontrado() throws Exception {
        when(usuariosService.logar(any(LogarUsuarioRequest.class)))
                .thenThrow(new RecursoNaoEncontradoException("Usuário não encontrado"));

        mockMvc.perform(
                post("/usuarios/login")
                        .content("""
                                {
                                    "email": "%s",
                                    "senha": "%s"
                                }
                                """.formatted(EMAIL, SENHA))
                        .contentType(MediaType.APPLICATION_JSON)
        )
                .andExpect(status().isNotFound());
    }

    @Test
    public void logarTestSenhaIncorreta() throws Exception {
        when(usuariosService.logar(any(LogarUsuarioRequest.class)))
                .thenThrow(new RecursoNaoAutenticadoException("Senha incorreta"));

        mockMvc.perform(
                        post("/usuarios/login")
                                .content("""
                                {
                                    "email": "%s",
                                    "senha": "%s"
                                }
                                """.formatted(EMAIL, SENHA))
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isUnauthorized());
    }

    @Test
    public void logarSucesso() throws Exception {
        when(usuariosService.logar(any(LogarUsuarioRequest.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.OK).body(new TokenResponse(TOKEN)));

        mockMvc.perform(
                        post("/usuarios/login")
                                .content("""
                                {
                                    "email": "%s",
                                    "senha": "%s"
                                }
                                """.formatted(EMAIL, SENHA))
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.Token.token").value(TOKEN));
    }

    /////////////////////////////////////////////////////////////////////////////////
    /// listarUsuarios()
    /////////////////////////////////////////////////////////////////////////////////

    @Test
    public void listarUsuarios() throws Exception {
        int page = 0, size = 10;

        List<UsuarioResponse> lista = new ArrayList<>();
        lista.add(new UsuarioResponse(new Usuario(NOME, EMAIL, SENHA_CRIPTOGRAFADA, ROLE_USUARIO)));

        Page<UsuarioResponse> pagina = new PageImpl<>(lista, PageRequest.of(page, size), lista.size());

        when(usuariosService.listarUsuarios(anyInt() ,anyInt()))
                .thenReturn(pagina);

        mockMvc.perform(
                get("/usuarios/listar")
                        .param("page", Integer.toString(page))
                        .param("size", Integer.toString(size))
                        .contentType(MediaType.APPLICATION_JSON)
        )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.PageImpl.content").isArray())
                .andExpect(jsonPath("$.PageImpl.content[0].nome").value(NOME))
                .andExpect(jsonPath("$.PageImpl.content[0].email").value(EMAIL))
                .andExpect(jsonPath("$.PageImpl.content[0].role").value(ROLE_USUARIO.name()))
                .andExpect(jsonPath("$.PageImpl.totalElements").value(lista.size()))
                .andExpect(jsonPath("$.PageImpl.totalPages").value(1))
                .andExpect(jsonPath("$.PageImpl.size").value(size))
                .andExpect(jsonPath("$.PageImpl.number").value(page));
    }

    /////////////////////////////////////////////////////////////////////////////////
    /// atualizarUsuario()
    /////////////////////////////////////////////////////////////////////////////////

    @Test
    public void atualizarUsuarioTestUsuarioNaoEncontrado() throws Exception {
        when(usuariosService.atualizarUsuario(any(), any(AtualizarUsuarioRequest.class)))
                .thenThrow(new RecursoNaoEncontradoException("usuario não encontrado"));

        mockMvc.perform(
                patch("/usuarios/atualizar")
                        .with(
                                user(NOME)
                                        .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                        )
                        .content("{}")
                        .contentType(MediaType.APPLICATION_JSON)
        )
                .andExpect(status().isNotFound());
    }

    @Test
    public void atualizarUsuarioTestUsuarioNaoEhAdminEQuerSerAdmin() throws Exception {
        when(usuariosService.atualizarUsuario(any(), any(AtualizarUsuarioRequest.class)))
                .thenThrow(new RecursoNaoAutorizadoException("Apenas ADMINs podem definir outros ADMINs"));

        mockMvc.perform(
                        patch("/usuarios/atualizar")
                                .with(
                                        user(NOME)
                                                .authorities(new SimpleGrantedAuthority("ROLE_USUARIO"))
                                )
                                .content("""
                                        {
                                            "nome": "%s",
                                            "senha": "%s",
                                            "email": "%s",
                                            "role": "%s"
                                        }
                                        """.formatted(NOME, SENHA, EMAIL, ROLE_ADMIN))
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isForbidden());
    }

    @Test
    public void atualizarUsuarioTestSucesso() throws Exception {
        when(usuariosService.atualizarUsuario(any(), any(AtualizarUsuarioRequest.class)))
                .thenReturn(ResponseEntity.status(HttpStatus.OK).body(
                        new AtualizarUsuarioResponse(
                                new UsuarioResponse(NOME, EMAIL, ROLE_ADMIN), TOKEN)
                        )
                );

        mockMvc.perform(
                        patch("/usuarios/atualizar")
                                .with(
                                        user(NOME)
                                                .authorities(new SimpleGrantedAuthority("ROLE_ADMIN"))
                                )
                                .content("""
                                        {
                                            "nome": "%s",
                                            "senha": "%s",
                                            "email": "%s",
                                            "role": "%s"
                                        }
                                        """.formatted(NOME, SENHA, EMAIL, ROLE_ADMIN))
                                .contentType(MediaType.APPLICATION_JSON)
                )
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.DadosAtualizados.usuario.nome").value(NOME))
                .andExpect(jsonPath("$.DadosAtualizados.usuario.email").value(EMAIL))
                .andExpect(jsonPath("$.DadosAtualizados.usuario.role").value(ROLE_ADMIN.name()))
                .andExpect(jsonPath("$.DadosAtualizados.token").value(TOKEN));
    }

    /////////////////////////////////////////////////////////////////////////////////
    /// excluirUsuario()
    /////////////////////////////////////////////////////////////////////////////////

    @Test
    public void excluirUsuarioTestUsuarioNaoEncontrado() throws Exception {
        when(usuariosService.excluirUsuario(any()))
                .thenThrow(new RecursoNaoEncontradoException("Usuario não encontrado"));

        mockMvc.perform(
                delete("/usuarios/excluir")
                        .with(user(NOME))
        )
                .andExpect(status().isNotFound());
    }

    @Test
    public void excluirUsuarioSucesso() throws Exception {
        when(usuariosService.excluirUsuario(any()))
                .thenReturn(ResponseEntity.status(HttpStatus.OK).body("Usuario excluído com êxito!"));

        mockMvc.perform(
                        delete("/usuarios/excluir")
                                .with(user(NOME))
                )
                .andExpect(status().isOk())
                .andExpect(content().string("Usuario excluído com êxito!"));
    }
}
