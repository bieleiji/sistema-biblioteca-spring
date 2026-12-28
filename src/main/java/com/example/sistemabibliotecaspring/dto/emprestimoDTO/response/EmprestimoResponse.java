package com.example.sistemabibliotecaspring.dto.emprestimoDTO.response;

import com.example.sistemabibliotecaspring.dto.livroDTO.response.LivroResponse;
import com.example.sistemabibliotecaspring.dto.usuarioDTO.response.UsuarioResponse;
import com.example.sistemabibliotecaspring.model.Emprestimo;
import com.fasterxml.jackson.annotation.JsonRootName;

import java.time.LocalDate;

@JsonRootName("Emprestimo")
public class EmprestimoResponse {
    private long id;
    private UsuarioResponse usuarioResponse;
    private LivroResponse livroResponse;
    private LocalDate dataEmprestimo;
    private LocalDate dataDevolucao;
    private boolean devolvido;

    public EmprestimoResponse() {}

    public EmprestimoResponse(Emprestimo emprestimo) {
        this.id = emprestimo.getId();
        this.usuarioResponse = new UsuarioResponse(emprestimo.getUsuario());
        this.livroResponse = new LivroResponse(emprestimo.getLivro());
        this.dataEmprestimo = emprestimo.getDataEmprestimo();
        this.dataDevolucao = emprestimo.getDataDevolucao();
        this.devolvido = emprestimo.isDevolvido();
    }

    public EmprestimoResponse(long id, UsuarioResponse usuarioResponse, LivroResponse livroResponse,
                              LocalDate dataEmprestimo, LocalDate dataDevolucao, boolean devolvido) {
        this.id = id;
        this.usuarioResponse = usuarioResponse;
        this.livroResponse = livroResponse;
        this.dataEmprestimo = dataEmprestimo;
        this.dataDevolucao = dataDevolucao;
        this.devolvido = devolvido;
    }

    public long getId() {
        return id;
    }

    public UsuarioResponse getUsuario() {
        return usuarioResponse;
    }

    public LivroResponse getLivro() {
        return livroResponse;
    }

    public LocalDate getDataEmprestimo() {
        return dataEmprestimo;
    }

    public LocalDate getDataDevolucao() {
        return dataDevolucao;
    }

    public boolean isDevolvido() {
        return devolvido;
    }
}
