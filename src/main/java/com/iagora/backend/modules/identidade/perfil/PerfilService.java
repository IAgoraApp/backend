package com.iagora.backend.modules.identidade.perfil;

import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.modules.endereco.EnderecoRequest;
import com.iagora.backend.modules.endereco.EnderecoResponse;
import com.iagora.backend.modules.endereco.EnderecoService;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import com.iagora.backend.modules.identidade.autenticacao.User;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PerfilService {

  private final PerfilRepository perfilRepository;
  private final EnderecoService enderecos;
  private final EntityManager entityManager;
  private final CatalogoAvatares avatares;

  public PerfilService(PerfilRepository perfilRepository, EnderecoService enderecos,
      EntityManager entityManager, CatalogoAvatares avatares) {
    this.perfilRepository = perfilRepository;
    this.enderecos = enderecos;
    this.entityManager = entityManager;
    this.avatares = avatares;
  }

  public void criar(User user) {
    if (perfilRepository.existsByUser_Id(user.getId())) {
      throw new RegraNegocioException("Usuário já possui perfil", HttpStatus.CONFLICT);
    }

    String nome = "Usuário " + UUID.randomUUID().toString().substring(0, 8);
    Perfil perfil = new Perfil(user, nome, 2);
    perfil.setFoto(CatalogoAvatares.PADRAO);
    perfil.definirOnboardingConcluido(false);
    perfilRepository.save(perfil);
  }

  @Transactional
  public PerfilResponse buscarPorId(Integer id) {
    Perfil perfil = perfilRepository
      .findById(id)
      .orElseThrow(() ->
        new RegraNegocioException(
          "Perfil não encontrado",
          HttpStatus.NOT_FOUND
        )
      );
    return new PerfilResponse(
      perfil.getId(),
      perfil.getUser().getId(),
      perfil.getEnderecoId(),
      perfil.getNome(),
      avatares.exibir(perfil.getFoto()),
      perfil.getTipo(),
      perfil.onboardingPendente(),
      perfil.dadosPessoaisCompletos(),
      perfil.getIdade()
    );
  }

  @Transactional
  public PerfilResponse buscarPorUserId(Integer userId) {
    Perfil perfil = perfilRepository.findByUser_Id(userId)
      .orElseThrow(() -> new RegraNegocioException(
        "Perfil não encontrado", HttpStatus.NOT_FOUND
      ));

    return new PerfilResponse(
      perfil.getId(),
      perfil.getUser().getId(),
      perfil.getEnderecoId(),
      perfil.getNome(),
      avatares.exibir(perfil.getFoto()),
      perfil.getTipo(),
      perfil.onboardingPendente(),
      perfil.dadosPessoaisCompletos(),
      perfil.getIdade()
    );
  }

  @Transactional
  public void atualizar(Integer id, PerfilRequest request) {
    Perfil perfil = buscar(id);

    if (request.nome() != null) {
      if (request.nome().isBlank() || request.nome().length() > 150) {
        throw new RegraNegocioException(
          "Nome deve ter entre 1 e 150 caracteres", HttpStatus.BAD_REQUEST
        );
      }
      perfil.setNome(request.nome());
    }

    if (request.foto() != null) {
      perfil.setFoto(avatares.paraSalvar(request.foto()));
    }

    if (request.tipo() != null) {
      if (request.tipo() != 1 && request.tipo() != 2) {
        throw new RegraNegocioException(
          "Tipo do perfil deve ser 1 ou 2", HttpStatus.BAD_REQUEST
        );
      }
      perfil.setTipo(request.tipo());
      perfil.definirOnboardingConcluido(true);
    }

    if (request.enderecoId() != null) {
      if (request.enderecoId() <= 0) {
        throw new RegraNegocioException(
          "Endereço deve possuir um ID válido", HttpStatus.BAD_REQUEST
        );
      }
      if (!request.enderecoId().equals(perfil.getEnderecoId())) {
        enderecos.verificarProprietario(request.enderecoId(), perfil.getUser().getId());
      }
      perfil.setEnderecoId(request.enderecoId());
    }

    perfilRepository.save(perfil);
  }

  @Transactional
  public void completarDadosPessoais(Integer id, String nome, String cpf, LocalDate nascimento) {
    Perfil perfil = buscar(id);
    entityManager.refresh(perfil, LockModeType.PESSIMISTIC_WRITE);
    if (nome == null || nome.strip().length() > 150 || nome.strip().split("\\s+").length < 2) {
      throw new RegraNegocioException("Informe seu nome completo.", HttpStatus.BAD_REQUEST);
    }
    String documento = cpf == null ? "" : cpf.strip().replaceAll("[.\\-]", "");
    if (!documento.matches("[0-9]{11}") || documento.matches("([0-9])\\1{10}")
        || digitoCpf(documento, 9) != documento.charAt(9) - '0'
        || digitoCpf(documento, 10) != documento.charAt(10) - '0') {
      throw new RegraNegocioException("Informe um CPF válido.", HttpStatus.BAD_REQUEST);
    }
    if (nascimento == null || nascimento.isAfter(LocalDate.now(ZoneId.of("America/Sao_Paulo")))) {
      throw new RegraNegocioException("Informe uma data de nascimento válida.", HttpStatus.BAD_REQUEST);
    }
    if (perfil.dadosPessoaisCompletos()) {
      throw new RegraNegocioException("Os dados de identificação já foram cadastrados.", HttpStatus.CONFLICT);
    }
    if (perfilRepository.existsByCpf(documento)) {
      throw new RegraNegocioException("CPF já cadastrado. Entre na sua conta ou recupere o acesso.", HttpStatus.CONFLICT);
    }
    perfil.definirDadosPessoais(nome.strip(), documento, nascimento);
  }

  private int digitoCpf(String cpf, int tamanho) {
    int soma = 0;
    for (int i = 0; i < tamanho; i++) soma += (cpf.charAt(i) - '0') * (tamanho + 1 - i);
    int resultado = (soma * 10) % 11;
    return resultado == 10 ? 0 : resultado;
  }

  @Transactional
  public EnderecoResponse consultarEndereco(Integer id) {
    return enderecos.buscarSeExistir(buscar(id).getEnderecoId());
  }

  @Transactional
  public void salvarEndereco(Integer id, EnderecoRequest endereco) {
    Perfil perfil = buscar(id);
    entityManager.refresh(perfil, LockModeType.PESSIMISTIC_WRITE);
    perfil.setEnderecoId(enderecos.salvarResidencia(perfil.getEnderecoId(), perfil.getUser().getId(), endereco));
  }

  @Transactional
  public void removerEndereco(Integer id) {
    Perfil perfil = buscar(id);
    entityManager.refresh(perfil, LockModeType.PESSIMISTIC_WRITE);
    perfil.setEnderecoId(null);
  }

  @Transactional
  public java.util.Set<String> progressoGuia(Integer id, String passo) {
    Perfil perfil = buscar(id);
    if (passo != null) entityManager.refresh(perfil, LockModeType.PESSIMISTIC_WRITE);
    var concluidos = new java.util.TreeSet<String>();
    if (perfil.getProgressoGuiaGora() != null && !perfil.getProgressoGuiaGora().isBlank())
      concluidos.addAll(java.util.Arrays.asList(perfil.getProgressoGuiaGora().split(",")));
    if (passo != null) {
      if (!passo.matches("(financas:(renda|gasto)|(primeiro-passo|dinheiro|imovel|essenciais|cozinha|limpeza|manutencao|primeira-semana):(tutorial|quiz|pratica|dica):[0-9]{1,9})")
          || (concluidos.size() >= 300 && !concluidos.contains(passo))) {
        throw new RegraNegocioException("Passo do guia inválido.", HttpStatus.BAD_REQUEST);
      }
      concluidos.add(passo);
      perfil.setProgressoGuiaGora(String.join(",", concluidos));
    }
    return concluidos;
  }

  private Perfil buscar(Integer id) {
    Perfil perfil = perfilRepository
      .findById(id)
      .orElseThrow(() ->
        new RegraNegocioException(
          "Perfil não encontrado",
          HttpStatus.NOT_FOUND
        )
      );
    return perfil;
  }

  @Transactional
  public void apagarPorUserId(Integer userId) {
    perfilRepository.deleteByUser_Id(userId);
  }

}
