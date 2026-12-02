package com.iagora.backend.modules.identidade.autenticacao;

import java.time.LocalDate;

public record CadastroRequest(String email, String senha, Integer tipo,
                              String nomeCompleto, String cpf, LocalDate dataNascimento) {
    public CadastroRequest(String email, String senha, Integer tipo) {
        this(email, senha, tipo, null, null, null);
    }

}