package com.example.sistemabibliotecaspring.service;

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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class UsuariosService {
    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private UsuariosRepository usuariosRepository;

    @Autowired
    private TokenService tokenService;

    private boolean ehEmailRepetido(String email) {
        return (usuariosRepository.findByEmail(email).isPresent());
    }

    public ResponseEntity<UsuarioResponse> salvarUsuario(SalvarUsuarioRequest salvarUsuarioRequest, Authentication authentication) {
        Usuario usuario = new Usuario();

        if(salvarUsuarioRequest.getRole() == null) salvarUsuarioRequest.setRole(Role.USUARIO);

        usuario.setSenha(passwordEncoder.encode(salvarUsuarioRequest.getSenha()));
        usuario.setNome(salvarUsuarioRequest.getNome());

        if (ehEmailRepetido(salvarUsuarioRequest.getEmail()))
            throw new RecursoEmConflitoException("email já está sendo utilizado");
        else usuario.setEmail(salvarUsuarioRequest.getEmail());

        boolean ehAdminAutenticado =
                authentication != null &&
                authentication.isAuthenticated() &&
                authentication.getAuthorities().stream().anyMatch(
                        a -> a.getAuthority().equals("ROLE_ADMIN"));

        boolean ehRolePublica = !salvarUsuarioRequest.getRole().equals(Role.ADMIN);

        if(ehRolePublica || ehAdminAutenticado) {
                usuario.setRole(salvarUsuarioRequest.getRole());
        } else throw new RecursoNaoAutorizadoException("Apenas ADMINs podem definir outros ADMINs");

        return ResponseEntity.status(HttpStatus.CREATED).body(new UsuarioResponse(usuariosRepository.save(usuario)));
    }

    public ResponseEntity<TokenResponse> logar(LogarUsuarioRequest logarUsuarioRequest) {
        Usuario usuario = usuariosRepository.findByEmail(logarUsuarioRequest.getEmail())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado"));

        if(!passwordEncoder.matches(logarUsuarioRequest.getSenha(), usuario.getSenha()))
            throw new RecursoNaoAutenticadoException("Senha incorreta");

        return ResponseEntity.status(HttpStatus.OK).body(new TokenResponse(tokenService.gerarToken(usuario)));
    }

    public Page<UsuarioResponse> listarUsuarios(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return usuariosRepository.findAll(pageable).map(UsuarioResponse::new);
    }

    private static boolean ehCampoAtualizavel(String dadoNovo) {
        return (dadoNovo != null && !dadoNovo.isBlank());
    }

    public ResponseEntity<AtualizarUsuarioResponse> atualizarUsuario(Authentication authentication,
                                                                     AtualizarUsuarioRequest atualizarUsuarioRequest) {

        Usuario usuario = usuariosRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new RecursoNaoEncontradoException("usuario não encontrado"));

        String role = authentication.getAuthorities().toString();

        if(atualizarUsuarioRequest.getRole() != null)
            if (role.contains("ROLE_ADMIN") || (!atualizarUsuarioRequest.getRole().equals(Role.ADMIN)))
                usuario.setRole(atualizarUsuarioRequest.getRole());
            else throw new RecursoNaoAutorizadoException("Apenas ADMINs podem definir outros ADMINs");

        if (ehCampoAtualizavel(atualizarUsuarioRequest.getNome()))
            usuario.setNome(atualizarUsuarioRequest.getNome());

        if (ehCampoAtualizavel(atualizarUsuarioRequest.getSenha()))
            usuario.setSenha(passwordEncoder.encode(atualizarUsuarioRequest.getSenha()));

        if (ehCampoAtualizavel(atualizarUsuarioRequest.getEmail()))
            usuario.setEmail(atualizarUsuarioRequest.getEmail());

        usuariosRepository.save(usuario);

        return ResponseEntity.status(HttpStatus.OK).body(
                new AtualizarUsuarioResponse(
                        new UsuarioResponse(usuario),
                        tokenService.gerarToken(usuario)
                )
        );
    }

    public ResponseEntity<String> excluirUsuario(Authentication authentication) {
        Usuario usuario = usuariosRepository.findByEmail(authentication.getName())
                .orElseThrow(()-> new RecursoNaoEncontradoException("Usuario não encontrado"));

        usuariosRepository.delete(usuario);
        return ResponseEntity.status(HttpStatus.OK).body("Usuario excluído com êxito!");
    }
}
