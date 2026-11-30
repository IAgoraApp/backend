package com.iagora.backend.modules.identidade.autenticacao;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoginGoogleController {

  private final LoginGoogleService google;

  private final ConfirmacaoEmailService confirmacaoEmail;

  public LoginGoogleController(LoginGoogleService google, ConfirmacaoEmailService confirmacaoEmail) {
    this.google = google;
    this.confirmacaoEmail = confirmacaoEmail;
  }

  @PostMapping("/user/login/google")
  public LoginResponse logar(@RequestBody CredencialGoogle request) {
    var sessao = google.logar(request.credential(), request.senha(), request.tipo());
    return sessao.token() == null
      ? sessao.comSolicitacao(confirmacaoEmail.solicitar(sessao.email())) : sessao;
  }

  public record CredencialGoogle(String credential, String senha, Integer tipo) {}
}
