package com.iagora.backend.modules.comercial.assinatura;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssinaturaRepository extends JpaRepository<Assinatura, Integer> {
    List<Assinatura> findByUser_IdOrderByIdDesc(Integer userId);

    @org.springframework.data.jpa.repository.Query("""
      select a.id from Assinatura a where a.status = 'ativa' and a.plano.ativo = true
      and a.plano.codigoComercial in ('CASA_EM_ORDEM', 'INDEPENDENCIA')
      and a.proximaCobranca <= :agora
      and exists (select p.id from Pagamento p where p.assinatura = a and p.status = 'pago' and p.gateway = 'teste')
      order by a.proximaCobranca, a.id
      """)
    List<Integer> vencidasEmTeste(@org.springframework.data.repository.query.Param("agora") java.time.LocalDateTime agora,
        org.springframework.data.domain.Pageable limite);
    Optional<Assinatura> findFirstByUser_IdAndStatusInOrderByIdDesc(Integer userId, List<String> status);
    Optional<Assinatura> findFirstByUser_IdAndUser_TipoAndStatusAndPlano_PrecoGreaterThanOrderByIdDesc(
        Integer userId, Integer tipo, String status, BigDecimal preco);
    List<Assinatura> findByUser_TipoAndStatusAndPlano_CodigoComercialAndProximaCobrancaAfter(
        Integer tipo, String status, String codigo, java.time.LocalDateTime agora);
    boolean existsByUser_IdAndUser_TipoAndStatusAndPlano_CodigoComercialAndProximaCobrancaAfter(
        Integer userId, Integer tipo, String status, String codigo, java.time.LocalDateTime agora);
}
