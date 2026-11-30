package com.iagora.backend.modules.assistente;

import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.modules.comercial.assinatura.AssinaturaService;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
class AcessoAssistente {
  private final AssinaturaService assinaturas;

  AcessoAssistente(AssinaturaService assinaturas) {
    this.assinaturas = assinaturas;
  }

  boolean permitido(JwtAuthenticationToken autenticacao) {
    return assinaturas.limiteGora(usuario(autenticacao)) > 0;
  }

  int exigir(JwtAuthenticationToken autenticacao) {
    int id = usuario(autenticacao);
    if (assinaturas.limiteGora(id) <= 0) {
      throw new RegraNegocioException(
        "O Assistente IA requer uma assinatura paga e ativa.", HttpStatus.FORBIDDEN);
    }
    return id;
  }

  private static int usuario(JwtAuthenticationToken autenticacao) {
    if (autenticacao == null) {
      throw new RegraNegocioException("Faça login para usar o assistente.", HttpStatus.UNAUTHORIZED);
    }
    return Integer.parseInt(autenticacao.getName());
  }
}
