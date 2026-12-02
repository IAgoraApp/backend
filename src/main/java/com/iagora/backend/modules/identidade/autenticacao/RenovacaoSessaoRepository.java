package com.iagora.backend.modules.identidade.autenticacao;

import jakarta.persistence.LockModeType;
import java.time.Instant;
import java.util.Optional;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

interface RenovacaoSessaoRepository extends JpaRepository<RenovacaoSessao, String> {
  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select sessao from RenovacaoSessao sessao where sessao.hash = :hash")
  Optional<RenovacaoSessao> bloquear(@Param("hash") String hash);

  @Modifying
  @Query("delete from RenovacaoSessao sessao where sessao.usuario.id = :id and sessao.expiraEm <= :agora")
  void limparExpiradas(@Param("id") int id, @Param("agora") Instant agora);
}
