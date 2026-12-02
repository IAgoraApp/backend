package com.iagora.backend.modules.identidade.autenticacao;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class LoginGoogleController {

  private final LoginGoogleService google;

  private final RenovacaoSessaoService renovacao;

  public LoginGoogleController(LoginGoogleService google, RenovacaoSessaoService renovacao) {
    this.renovacao = renovacao;
    this.google = google;
  }

  @PostMapping("/user/login/google")
  public LoginResponse logar(@RequestBody CredencialGoogle request) {
    return renovacao.abrir(google.logar(request.credential(), request.senha(), request.tipo()));
  }

  public record CredencialGoogle(String credential, String senha, Integer tipo) {}
}
