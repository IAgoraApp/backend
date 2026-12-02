package com.iagora.backend.modules.comercial.pagamento;

import com.iagora.backend.modules.comercial.assinatura.AssinaturaRepository;
import java.time.LocalDateTime;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.data.domain.PageRequest;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@Profile("demo & !prod & !production")
@ConditionalOnProperty(name = "iagora.pagamentos.teste", havingValue = "true")
class RenovacaoMensalDemo {
  private final AssinaturaRepository assinaturas;
  private final PagamentoService pagamentos;

  RenovacaoMensalDemo(AssinaturaRepository assinaturas, PagamentoService pagamentos) {
    this.assinaturas = assinaturas;
    this.pagamentos = pagamentos;
  }

  @Scheduled(initialDelay = 60000, fixedDelay = 60000)
  public void renovar() {
    for (int id : assinaturas.vencidasEmTeste(LocalDateTime.now(), PageRequest.of(0, 50))) {
      try {
        pagamentos.renovarAssinaturaEmTeste(id);
      } catch (RuntimeException falha) {
        LoggerFactory.getLogger(RenovacaoMensalDemo.class).warn("Falha ao renovar a assinatura simulada {}", id, falha);
      }
    }
  }
}
