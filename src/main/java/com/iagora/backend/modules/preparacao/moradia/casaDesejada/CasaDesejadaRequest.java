package com.iagora.backend.modules.preparacao.moradia.casaDesejada;

import com.iagora.backend.modules.endereco.EnderecoRequest;
import java.math.BigDecimal;

public record CasaDesejadaRequest(
    Integer enderecoId,
    String titulo,
    String descricao,
    String tipo,
    BigDecimal valor,
    String valorTipo,
    String mobilia,
    Integer userId,
    EnderecoRequest endereco,
    @jakarta.validation.Valid DadosAnuncio dadosAnuncio,
    Boolean confirmado
) {
    public CasaDesejadaRequest(Integer enderecoId, String titulo, String descricao, String tipo,
            BigDecimal valor, String valorTipo, String mobilia, Integer userId, EnderecoRequest endereco) {
        this(enderecoId, titulo, descricao, tipo, valor, valorTipo, mobilia, userId, endereco, null, null);
    }
}
