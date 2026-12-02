package com.iagora.backend.modules.assistente;

import com.iagora.backend.exception.RegraNegocioException;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

@Component
class AcessoAssistente {
  private final FranquiaGora franquia;

  AcessoAssistente(FranquiaGora franquia) {
    this.franquia = franquia;
  }

  boolean permitido(JwtAuthenticationToken autenticacao) {
    return franquia.temAcesso(usuario(autenticacao));
  }

  int exigir(JwtAuthenticationToken autenticacao) {
    int id = usuario(autenticacao);
    if (!franquia.temAcesso(id)) {
      throw new RegraNegocioException(
        "O acesso inicial à Gora expirou. Escolha um plano para continuar.", HttpStatus.FORBIDDEN);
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
