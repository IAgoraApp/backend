package com.iagora.backend.modules.marketplace.servicoContratado;

import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.modules.comercial.assinatura.AssinaturaService;
import com.iagora.backend.modules.endereco.EnderecoService;
import com.iagora.backend.modules.identidade.perfil.Perfil;
import com.iagora.backend.modules.identidade.perfil.PerfilRepository;
import com.iagora.backend.modules.marketplace.propostaAtendimento.PropostaAtendimentoRepository;
import com.iagora.backend.modules.marketplace.servico.ServicoService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class ServicoContratadoService {
    private final ServicoContratadoRepository repository;
    private final PerfilRepository perfilRepository;
    private final ServicoService servicoService;
    private final EntityManager entityManager;
    private final EnderecoService enderecos;
    private final PropostaAtendimentoRepository propostaRepository;
    private final AssinaturaService assinaturas;
    private final boolean pagamentosTeste;

    public ServicoContratadoService(ServicoContratadoRepository repository, PerfilRepository perfilRepository,
                                    ServicoService servicoService, EntityManager entityManager,
                                    PropostaAtendimentoRepository propostaRepository, EnderecoService enderecos,
                                    AssinaturaService assinaturas,
                                    @Value("${iagora.pagamentos.teste:false}") boolean pagamentosTeste) {
        this.repository = repository;
        this.perfilRepository = perfilRepository;
        this.servicoService = servicoService;
        this.entityManager = entityManager;
        this.propostaRepository = propostaRepository;
        this.enderecos = enderecos;
        this.assinaturas = assinaturas;
        this.pagamentosTeste = pagamentosTeste;
    }

    public ServicoContratado buscar(Integer id) {
        if (id == null) {
            throw new RegraNegocioException("Informe o identificador", HttpStatus.BAD_REQUEST);
        }
        return repository.findById(id)
            .orElseThrow(() -> new RegraNegocioException("Registro não encontrado", HttpStatus.NOT_FOUND));
    }

    @Transactional
    public ServicoContratadoResponse contratar(Integer servicoId, ServicoContratadoRequest request, Integer userId) {
        var perfil = perfilRepository.findByUser_Id(userId)
            .orElseThrow(() -> new RegraNegocioException("Somente um usuário comum pode contratar serviços", HttpStatus.FORBIDDEN));
        if (!Integer.valueOf(1).equals(perfil.getUser().getTipo())) {
            throw new RegraNegocioException("Somente um usuário comum pode contratar serviços", HttpStatus.FORBIDDEN);
        }

        exigirMaioridade(perfil);
        var servico = servicoService.buscarVisivel(servicoId);
        var item = new ServicoContratado();
        item.setPerfil(perfil);
        item.setServico(servico);
        item.setDataContratacao(LocalDateTime.now());
        item.setValor(servico.getPreco() != null ? servico.getPreco() : BigDecimal.ZERO);
        item.exigirPagamentoPlataforma(pagamentosTeste);
        aplicar(item, request);
        return resposta(repository.save(item));
    }

    @Transactional
    public ServicoContratadoResponse contratarDiretoEmTeste(Integer servicoId, ServicoContratadoRequest request, Integer userId) {
        if (!pagamentosTeste) {
            throw new RegraNegocioException("Contratação simulada indisponível.", HttpStatus.CONFLICT);
        }
        var perfil = perfilRepository.findByUser_Id(userId)
            .orElseThrow(() -> new RegraNegocioException("Somente contas pessoais podem contratar.", HttpStatus.FORBIDDEN));
        if (!Integer.valueOf(1).equals(perfil.getUser().getTipo())) {
            throw new RegraNegocioException("Somente contas pessoais podem contratar.", HttpStatus.FORBIDDEN);
        }
        entityManager.refresh(perfil, LockModeType.PESSIMISTIC_WRITE);
        exigirMaioridade(perfil);

        var servico = servicoService.buscarVisivel(servicoId);
        if (!"fixo".equals(servico.getTipoPreco()) || servico.getPreco() == null || servico.getPreco().signum() <= 0
                || request.valor() == null || request.valor().compareTo(servico.getPreco()) != 0) {
            throw new RegraNegocioException("Confira o preço atual do serviço antes de contratar.", HttpStatus.CONFLICT);
        }
        if (request.endereco() == null && request.enderecoId() == null) {
            throw new RegraNegocioException("Informe o endereço de atendimento.", HttpStatus.BAD_REQUEST);
        }
        var existente = repository.findFirstByPerfil_IdAndServico_IdAndStatusInOrderByIdDesc(
            perfil.getId(), servicoId, List.of("pendente", "aceito", "em_andamento"));
        if (existente.isPresent()) {
            var pedido = existente.get();
            if (pedido.getPagoEm() != null && pedido.getValor().compareTo(request.valor()) == 0) return resposta(pedido);
            throw new RegraNegocioException("Já existe uma solicitação em aberto para este serviço.", HttpStatus.CONFLICT);
        }

        var item = new ServicoContratado();
        item.setPerfil(perfil);
        item.setServico(servico);
        item.setDataContratacao(LocalDateTime.now());
        item.setValor(servico.getPreco());
        item.exigirPagamentoPlataforma(true);
        aplicar(item, request);
        item.setStatus("aceito");
        registrarComissao(item);
        return resposta(repository.save(item));
    }

    @Transactional
    public List<ServicoContratadoResponse> minhas(Integer userId) {
        return repository.findByPerfil_User_IdOrderByIdDesc(userId).stream().map(this::resposta).toList();
    }

    @Transactional
    public List<ServicoContratadoResponse> recebidas(Integer userId) {
        return repository.findByServico_Empresa_User_IdOrderByIdDesc(userId).stream().map(this::resposta).toList();
    }

    @Transactional
    public ServicoContratadoResponse consultar(Integer id, Integer userId) {
        return resposta(buscarParticipante(id, userId, false));
    }

    @Transactional
    public void atualizar(Integer id, ServicoContratadoRequest request, Integer userId) {
        var item = buscarParticipante(id, userId, true);
        exigirCliente(item, userId);
        exigirStatus(item, "pendente");
        aplicar(item, request);
    }

    @Transactional
    public void cancelar(Integer id, Integer userId) {
        var item = buscarParticipante(id, userId, true);
        exigirCliente(item, userId);
        exigirStatus(item, "pendente");
        encerrarProposta(id);
        item.setStatus("cancelado");
    }

    @Transactional
    public void aceitar(Integer id, Integer userId) {
        mudarStatus(id, userId, "pendente", "aceito");
    }

    @Transactional
    public void recusar(Integer id, Integer userId) {
        mudarStatus(id, userId, "pendente", "recusado");
    }

    @Transactional
    public void iniciar(Integer id, Integer userId) {
        mudarStatus(id, userId, "aceito", "em_andamento");
    }

    @Transactional
    public ServicoContratadoResponse comprarEmTeste(Integer id, BigDecimal valorConfirmado, Integer userId) {
        var item = buscarParticipante(id, userId, true);
        exigirCliente(item, userId);
        exigirMaioridade(item.getPerfil());
        if (!pagamentosTeste || !item.exigePagamentoPlataforma()) {
            throw new RegraNegocioException("Pagamento pelo I Agora indisponível para este pedido", HttpStatus.CONFLICT);
        }
        if (valorConfirmado == null || item.getValor().signum() <= 0
                || valorConfirmado.compareTo(item.getValor()) != 0) {
            throw new RegraNegocioException("Confira o valor da proposta antes de comprar", HttpStatus.CONFLICT);
        }
        if (item.getPagoEm() != null) return resposta(item);
        exigirStatus(item, "aceito");
        registrarComissao(item);
        return resposta(item);
    }

    private void registrarComissao(ServicoContratado item) {
        var agora = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        var empresa = item.getServico().getEmpresa().getUser().getId();
        int taxa = assinaturas.temHolofoteAtivo(empresa, agora) ? 12 : 15;
        var comissao = item.getValor().multiply(BigDecimal.valueOf(taxa))
            .movePointLeft(2).setScale(2, RoundingMode.HALF_UP);
        item.registrarPagamento(agora, taxa, comissao);
    }

    @Transactional
    public void concluir(Integer id, Integer userId) {
        var item = mudarStatus(id, userId, "em_andamento", "concluido");
        item.setDataConclusao(LocalDateTime.now());
    }

    public ServicoContratado buscarParticipante(Integer id, Integer userId, boolean bloquear) {
        var item = buscar(id);
        if (bloquear) {
            entityManager.refresh(item, LockModeType.PESSIMISTIC_WRITE);
        }
        if (!cliente(item, userId) && !item.getServico().getEmpresa().getUser().getId().equals(userId)) {
            throw new RegraNegocioException("Acesso restrito aos participantes da contratação", HttpStatus.FORBIDDEN);
        }
        return item;
    }

    public void exigirCliente(ServicoContratado item, Integer userId) {
        if (!cliente(item, userId)) {
            throw new RegraNegocioException("Operação exclusiva do contratante", HttpStatus.FORBIDDEN);
        }
    }

    public void exigirStatus(ServicoContratado item, String status) {
        if (!status.equals(item.getStatus())) {
            throw new RegraNegocioException("Operação incompatível com o estado da contratação", HttpStatus.CONFLICT);
        }
    }

    public void exigirMaioridade(Perfil perfil) {
        Integer idade = perfil.getIdade();
        if (idade == null) {
            throw new RegraNegocioException("Complete seus dados pessoais no perfil para contratar serviços.", HttpStatus.FORBIDDEN);
        }
        if (idade < 18) {
            throw new RegraNegocioException("A contratação de serviços está disponível a partir de 18 anos.", HttpStatus.FORBIDDEN);
        }
    }

    private boolean cliente(ServicoContratado item, Integer userId) {
        return item.getPerfil().getUser().getId().equals(userId);
    }

    private ServicoContratado mudarStatus(Integer id, Integer userId, String anterior, String proximo) {
        var item = buscarParticipante(id, userId, true);
        if (!item.getServico().getEmpresa().getUser().getId().equals(userId)) {
            throw new RegraNegocioException("Operação exclusiva da empresa", HttpStatus.FORBIDDEN);
        }
        exigirStatus(item, anterior);
        if ("aceito".equals(proximo)) exigirMaioridade(item.getPerfil());
        if (item.exigePagamentoPlataforma()) {
            if ("aceito".equals(proximo)) {
                throw new RegraNegocioException("Envie uma proposta para o cliente confirmar", HttpStatus.CONFLICT);
            }
            if ("em_andamento".equals(proximo) && item.getPagoEm() == null) {
                throw new RegraNegocioException("Aguarde a confirmação do pagamento", HttpStatus.CONFLICT);
            }
        }
        if ("pendente".equals(anterior)) {
            encerrarProposta(id);
        }
        item.setStatus(proximo);
        return item;
    }

    private void encerrarProposta(Integer contratacaoId) {
        propostaRepository.findByContratado_IdAndStatus(contratacaoId, "pendente")
            .ifPresent(proposta -> proposta.setStatus("encerrada"));
    }

    private void aplicar(ServicoContratado item, ServicoContratadoRequest request) {
        int usuario = item.getPerfil().getUser().getId();
        if (request.endereco() != null) {
            item.setEnderecoId(enderecos.cadastrar(request.endereco(), usuario).id());
        } else if (request.enderecoId() != null && !request.enderecoId().equals(item.getEnderecoId())) {
            enderecos.verificarProprietario(request.enderecoId(), usuario);
            item.setEnderecoId(request.enderecoId());
        }
        if (request.descricao() != null) {
            item.setDescricao(request.descricao().strip());
        }
        if (request.dataAgendamento() != null) {
            item.setDataAgendamento(request.dataAgendamento());
        }
        if (request.valor() != null) {
            if (request.valor().signum() < 0 || request.valor().scale() > 2 || request.valor().precision() - request.valor().scale() > 8) {
                throw new RegraNegocioException("Campo valor inválido", HttpStatus.BAD_REQUEST);
            }
            item.setValor(request.valor());
        }
        if (item.getValor() == null) {
            throw new RegraNegocioException("Campo valor obrigatório", HttpStatus.BAD_REQUEST);
        }
    }

    public ServicoContratadoResponse resposta(ServicoContratado item) {
        return new ServicoContratadoResponse(
            item.getId(),
            item.getServico().getId(),
            item.getPerfil().getId(),
            item.getEnderecoId(),
            item.getDescricao(),
            item.getDataAgendamento(),
            item.getValor(),
            item.getStatus(),
            item.getDataContratacao(),
            item.getDataConclusao(),
            enderecos.buscarSeExistir(item.getEnderecoId()),
            item.exigePagamentoPlataforma(),
            item.getPagoEm(),
            item.getTaxaComissao(),
            item.getValorComissao(),
            item.getValorRepasse()
        );
    }
}

