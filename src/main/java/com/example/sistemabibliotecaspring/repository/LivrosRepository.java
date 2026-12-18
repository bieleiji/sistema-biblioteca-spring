package com.example.sistemabibliotecaspring.repository;

import com.example.sistemabibliotecaspring.model.Livro;
import org.jspecify.annotations.NullMarked;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface LivrosRepository extends JpaRepository<Livro, Long> {
    @NullMarked Page<Livro> findAll(Pageable pageable);
    Optional<Livro> findByNomeContainingIgnoreCase(String nome);
    Page<Livro> findById(long id, Pageable pageable);
    Page<Livro> findByNomeContainingIgnoreCase(String nome, Pageable pageable);
    Page<Livro> findByEmprestado(boolean emprestado, Pageable pageable);
    Page<Livro> findByNomeContainingIgnoreCaseAndEmprestado(String nome, Boolean emprestado, Pageable pageable);
}
