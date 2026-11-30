package com.iagora.backend.exception;

import org.springframework.http.HttpStatus;

public class RegraNegocioException extends RuntimeException {

    private final HttpStatus status;
    private final String codigo;

    public RegraNegocioException(String mensagem, HttpStatus status) {
        this(mensagem, status, null);
    }

    public RegraNegocioException(String mensagem, HttpStatus status, String codigo) {
        super(mensagem);
        this.status = status;
        this.codigo = codigo;
    }

    public String getCodigo() { return codigo; }

    public HttpStatus getStatus() {
        return status;
    }
}