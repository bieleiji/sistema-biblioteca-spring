package com.example.sistemabibliotecaspring.exception;

public class RecursoNaoAutenticadoException extends RuntimeException {
    public RecursoNaoAutenticadoException(String message) {
        super(message);
    }

    public RecursoNaoAutenticadoException(String message, Throwable e) {
        super(message, e);
    }
}
