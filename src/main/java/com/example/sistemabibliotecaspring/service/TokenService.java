package com.example.sistemabibliotecaspring.service;

import com.example.sistemabibliotecaspring.exception.RecursoNaoAutenticadoException;
import com.example.sistemabibliotecaspring.model.Usuario;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;


@Service
public class TokenService {
    private static final Logger log = LoggerFactory.getLogger(TokenService.class);
    protected final SecretKey secretKey;

    public TokenService(@Value("${jwt.secret-code}") String secret) {
        secretKey = Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }

    public String gerarToken(Usuario usuario) {
        return Jwts.builder()
                .subject(usuario.getEmail())
                .claim("Role", usuario.getRole().toString())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + 86400000))
                .signWith(secretKey)
                .compact();
    }

    public Claims obterClaims(String token) {
        try {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
        } catch (ExpiredJwtException e) {
            log.debug(e.getMessage());
            throw new RecursoNaoAutenticadoException("Token inválido", e);
        } catch (JwtException | IllegalArgumentException e) {
            log.warn(e.getMessage());
            throw new RecursoNaoAutenticadoException("Token inválido", e);
        }
    }

    public String extrairSubject(String token) {
        return obterClaims(token).getSubject();
    }
}
