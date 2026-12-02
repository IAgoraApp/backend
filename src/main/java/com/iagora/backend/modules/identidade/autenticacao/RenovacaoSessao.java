package com.iagora.backend.modules.identidade.autenticacao;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "renovacao_sessao")
class RenovacaoSessao {
  @Id @Column(length = 64)
  String hash;
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "usuario_id", nullable = false)
  @org.hibernate.annotations.OnDelete(action = org.hibernate.annotations.OnDeleteAction.CASCADE)
  User usuario;
  @Column(nullable = false, length = 43)
  String vinculo;
  @Column(nullable = false)
  Instant expiraEm;

  protected RenovacaoSessao() {}
}
