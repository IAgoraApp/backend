package com.iagora.backend.demo;

import com.iagora.backend.modules.identidade.autenticacao.AuthService;
import com.iagora.backend.modules.identidade.autenticacao.LoginResponse;
import com.iagora.backend.modules.identidade.autenticacao.RenovacaoSessaoService;
import org.springframework.context.annotation.Profile;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestParam;

@RestController
@Profile("!prod & !production")
public class DemoLoginController {
    private final AuthService autenticacao;
    private final RenovacaoSessaoService renovacao;

    public DemoLoginController(AuthService autenticacao, RenovacaoSessaoService renovacao) {
        this.autenticacao = autenticacao;
        this.renovacao = renovacao;
    }

    @PostMapping("/demo/login")
    public ResponseEntity<LoginResponse> entrar(@RequestParam(defaultValue = "moradia") String perfil) {
        return ResponseEntity.ok().cacheControl(CacheControl.noStore())
            .body(renovacao.abrir(autenticacao.logarDemo(perfil)));
    }
}
