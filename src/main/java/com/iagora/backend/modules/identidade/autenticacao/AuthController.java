package com.iagora.backend.modules.identidade.autenticacao;

import io.swagger.v3.oas.annotations.tags.Tag;
import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.security.MethodSecurityConfig.SomenteProprietario;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@Tag(name = "Identidade - Autenticação", description = "Cadastro, login e gerenciamento da conta.")
@RestController
public class AuthController {

  private final AuthService authService;

  private final ConfirmacaoEmailService confirmacaoEmail;

  private final RenovacaoSessaoService renovacao;

  public AuthController(AuthService authService, ConfirmacaoEmailService confirmacaoEmail, RenovacaoSessaoService renovacao) {
    this.renovacao = renovacao;
    this.authService = authService;
    this.confirmacaoEmail = confirmacaoEmail;
  }

  @PostMapping("/user/register")
  @ResponseStatus(HttpStatus.CREATED)
  public CadastroResponse cadastrar(@RequestBody CadastroRequest request) {
    if (Integer.valueOf(1).equals(request.tipo()) &&
        (request.nomeCompleto() == null || request.cpf() == null || request.dataNascimento() == null)) {
      throw new RegraNegocioException("Informe nome completo, CPF e data de nascimento.", HttpStatus.BAD_REQUEST);
    }
    var conta = renovacao.abrir(authService.cadastrar(request));
    return new CadastroResponse(conta.id(), conta.email(), conta.tipo(), false, conta);
  }

  @PostMapping("/user/verify-email")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void confirmar(@RequestBody ConfirmacaoRequest request) {
    confirmacaoEmail.confirmar(request.token());
  }

  @PostMapping("/user/resend-verification")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void reenviar(@RequestBody TokenResetRequest request) {
    if (!confirmacaoEmail.solicitar(request.email())) {
      throw new RegraNegocioException(
        "O envio de e-mail está indisponível. Tente novamente em alguns instantes.",
        HttpStatus.SERVICE_UNAVAILABLE
      );
    }
  }

  public record CadastroResponse(
    Integer id, String email, Integer tipo, boolean confirmacaoSolicitada, LoginResponse sessao
  ) {}
  public record ConfirmacaoRequest(String token) {}

  @PostMapping("/user/login")
  @ResponseStatus(HttpStatus.OK)
  public LoginResponse logar(@RequestBody LoginRequest request) {
    return renovacao.abrir(authService.logar(request));
  }

  public record TokenRenovacao(String renovacao) {}

  @PostMapping("/user/renovar-sessao")
  public org.springframework.http.ResponseEntity<LoginResponse> renovar(@RequestBody TokenRenovacao request) {
    return org.springframework.http.ResponseEntity.ok()
      .cacheControl(org.springframework.http.CacheControl.noStore())
      .body(renovacao.renovar(request.renovacao()));
  }

  @PostMapping("/user/revogar-sessao")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void revogar(@RequestBody TokenRenovacao request) { renovacao.revogar(request.renovacao()); }

  @SomenteProprietario
  @GetMapping({"/user/{id}", "/users/{id}"})
  public AuthResponse buscarPorId(@PathVariable Integer id) {
    return authService.buscarPorId(id);
  }

  @SomenteProprietario
  @DeleteMapping({"/user/{id}", "/users/{id}"})
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void apagarUsuario(@PathVariable Integer id) {
    authService.apagarUsuario(id);
  }

  @SomenteProprietario
  @PatchMapping({"/user/{id}", "/users/{id}"})
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void atualizarEmail(
    @PathVariable Integer id,
    @RequestBody MudarEmailRequest request
  ) {
    authService.mudarEmail(id, request);
  }

  @PostMapping("/user/reset-password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void redefinirSenha(@RequestBody MudarSenhaRequest request) {
    authService.redefinirSenha(request);
  }

  @PostMapping("/user/forgot-password")
  @ResponseStatus(HttpStatus.NO_CONTENT)
  public void esqueciSenha(@RequestBody TokenResetRequest request) {
    authService.esqueciSenha(request);
  }
}
