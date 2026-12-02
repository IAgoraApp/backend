package com.iagora.backend.modules.assistente;

import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.modules.casa.casa.CasaController;
import com.iagora.backend.modules.casa.cozinha.estoqueItem.EstoqueItemController;
import com.iagora.backend.modules.casa.cozinha.compras.ComprasController;
import com.iagora.backend.modules.casa.limpeza.comodo.ComodoController;
import com.iagora.backend.modules.casa.limpeza.limpeza.LimpezaController;
import com.iagora.backend.modules.preparacao.jornada.jornada.JornadaController;
import com.iagora.backend.modules.casa.cozinha.produto.ProdutoController;
import com.iagora.backend.modules.casa.cozinha.receita.ReceitaController;
import com.iagora.backend.modules.casa.tarefa.categoriaTarefa.CategoriaTarefaService;
import com.iagora.backend.modules.casa.tarefa.recorrenciaTarefa.RecorrenciaTarefaRequest;
import com.iagora.backend.modules.casa.tarefa.recorrenciaTarefa.RecorrenciaTarefaService;
import com.iagora.backend.modules.identidade.perfil.PerfilRepository;
import com.iagora.backend.modules.casa.tarefa.execucaoTarefa.ExecucaoTarefaController;
import com.iagora.backend.modules.casa.tarefa.execucaoTarefa.ExecucaoTarefaRequest;
import com.iagora.backend.modules.casa.tarefa.tarefa.TarefaController;
import com.iagora.backend.modules.casa.tarefa.tarefa.TarefaRequest;
import com.iagora.backend.modules.casa.tarefa.tarefa.TarefaResponse;
import com.iagora.backend.modules.financas.categoriaFinancas.CategoriaFinancasService;
import com.iagora.backend.modules.financas.transacaoFinanceira.PagarTransacaoRequest;
import com.iagora.backend.modules.financas.transacaoFinanceira.TransacaoFinanceiraController;
import com.iagora.backend.modules.financas.transacaoFinanceira.TransacaoFinanceiraRequest;
import com.iagora.backend.modules.financas.transacaoFinanceira.TransacaoFinanceiraResponse;
import com.iagora.backend.modules.preparacao.metaMudanca.MetaMudancaController;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashSet;
import java.util.stream.IntStream;
import tools.jackson.databind.node.JsonNodeFactory;
import tools.jackson.databind.JsonNode;
import java.util.List;
import java.util.Map;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/assistente")
public class AssistenteController {

  private final GeminiService gemini;
  @org.springframework.beans.factory.annotation.Value("${iagora.assistente.demo-publico:false}")
  private boolean demoPublico;
  private final AcessoAssistente acesso;
  private final FranquiaGora franquia;
  private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");
  private final CategoriaFinancasService categoriasFinancas;
  private final PerfilRepository perfis;
  private final RecorrenciaTarefaService recorrencias;
  private final EntityManager entityManager;
  private final ReceitaController receitas;
  private final CasaController casas;
  private final ComprasController compras;
  private final LimpezaController limpezas;
  private final ComodoController comodos;
  private final JornadaController jornadas;
  private final EstoqueItemController estoque;
  private final ProdutoController produtos;
  private final TarefaController tarefas;
  private final CategoriaTarefaService categorias;
  private final ExecucaoTarefaController execucoes;
  private final TransacaoFinanceiraController financas;
  private final MetaMudancaController metas;
  private final com.iagora.backend.modules.preparacao.moradia.casaDesejada.CasaDesejadaService imoveis;

  public AssistenteController(GeminiService gemini, AcessoAssistente acesso, FranquiaGora franquia, ReceitaController receitas,
      TarefaController tarefas, CategoriaTarefaService categorias,
      ExecucaoTarefaController execucoes, TransacaoFinanceiraController financas, MetaMudancaController metas,
      CasaController casas, EstoqueItemController estoque, ProdutoController produtos,
      CategoriaFinancasService categoriasFinancas, EntityManager entityManager,
      ComprasController compras, LimpezaController limpezas, JornadaController jornadas,
      ComodoController comodos,
      PerfilRepository perfis, RecorrenciaTarefaService recorrencias, com.iagora.backend.modules.preparacao.moradia.casaDesejada.CasaDesejadaService imoveis) {
    this.gemini = gemini;
    this.acesso = acesso;
    this.franquia = franquia;
    this.perfis = perfis;
    this.recorrencias = recorrencias;
    this.categoriasFinancas = categoriasFinancas;
    this.entityManager = entityManager;
    this.receitas = receitas;
    this.casas = casas;
    this.compras = compras;
    this.limpezas = limpezas;
    this.comodos = comodos;
    this.jornadas = jornadas;
    this.estoque = estoque;
    this.produtos = produtos;
    this.tarefas = tarefas;
    this.categorias = categorias;
    this.execucoes = execucoes;
    this.financas = financas;
    this.metas = metas;
    this.imoveis = imoveis;
  }

  public record Mensagem(
      @NotBlank @Pattern(regexp = "usuario|assistente") String papel,
      @NotBlank @Size(max = 4000) String texto) {}

  public record Pedido(
      @NotNull @Size(min = 1, max = 9) List<@NotNull @Valid Mensagem> mensagens,
      Boolean preparacao,
      JsonNode contextoDemo) {
    public Pedido(List<Mensagem> mensagens, Boolean preparacao) {
      this(mensagens, preparacao, null);
    }
  }

  public record SituacaoAcesso(boolean permitido) {}

  @GetMapping("/acesso")
  public ResponseEntity<SituacaoAcesso> acesso(JwtAuthenticationToken autenticacao) {
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
      .body(new SituacaoAcesso(acesso.permitido(autenticacao)));
  }

  @PostMapping("/conversas")
  public ResponseEntity<GeminiService.Resposta> conversar(@Valid @RequestBody Pedido pedido,
      JwtAuthenticationToken autenticacao) {
    int id = acesso.exigir(autenticacao);
    if (!pedido.mensagens().getLast().papel().equals("usuario")) {
      throw new RegraNegocioException("Envie uma mensagem para o assistente.", HttpStatus.BAD_REQUEST);
    }
    gemini.verificarConfiguracao();
    var perfil = perfis.findByUser_Id(id);
    boolean preparacao = perfil.map(item -> item.getTipo() == 2).orElse(false);
    String momentoMoradia = perfil.filter(item -> !item.onboardingPendente())
      .map(item -> preparacao ? "planejando a mudança" : "mora sozinho").orElse("não informado");
    var pedidoComPerfil = new Pedido(pedido.mensagens(), preparacao);
    var dados = ReceitaOrientacao.inicio(pedidoComPerfil) >= 0
      ? Map.of() : consultar(id, autenticacao, momentoMoradia);
    var reserva = franquia.reservar(id);
    try {
      return ResponseEntity.ok().cacheControl(CacheControl.noStore())
        .body(gemini.responder(pedidoComPerfil, dados));
    } catch (RuntimeException falha) {
      try {
        franquia.liberar(reserva);
      } catch (RuntimeException falhaAoLiberar) {
        falha.addSuppressed(falhaAoLiberar);
      }
      throw falha;
    }
  }

  @PostMapping("/demo/conversas")
  public ResponseEntity<GeminiService.Resposta> conversarNaDemo(@Valid @RequestBody Pedido pedido) {
    if (!demoPublico) {
      throw new RegraNegocioException("A demonstração pública do assistente está desativada.",
        HttpStatus.NOT_FOUND);
    }
    if (!pedido.mensagens().getLast().papel().equals("usuario")) {
      throw new RegraNegocioException("Envie uma mensagem para o assistente.", HttpStatus.BAD_REQUEST);
    }
    gemini.verificarConfiguracao();
    var pedidoDemo = new Pedido(pedido.mensagens(), pedido.preparacao());
    return ResponseEntity.ok().cacheControl(CacheControl.noStore())
      .body(gemini.responder(pedidoDemo, contextoSeguroDemo(pedido.contextoDemo())));
  }

  private static Object contextoSeguroDemo(JsonNode contexto) {
    return contexto != null && contexto.isObject()
      ? contexto : Map.of("perfil", "demonstração sem dados pessoais");
  }

  public record NovaTarefa(@NotBlank @Size(max = 150) String nome,
      @Size(max = 4000) String descricao, @NotNull @Positive Integer categoriaId,
      @NotBlank @Size(max = 150) String categoria, @NotNull LocalDateTime prazo,
      @NotBlank @Pattern(regexp = "unica|diaria|semanal|mensal") String frequencia) {}

  @PostMapping("/tarefas")
  @ResponseStatus(HttpStatus.CREATED)
  @Transactional
  public TarefaResponse criarTarefa(@Valid @RequestBody NovaTarefa pedido, JwtAuthenticationToken autenticacao) {
    int usuario = acesso.exigir(autenticacao);
    var categoria = categorias.buscarDoUsuario(pedido.categoriaId(), usuario);
    entityManager.refresh(categoria, LockModeType.PESSIMISTIC_WRITE);
    conferirCategoria(pedido.categoria(), categoria.getNome());
    var tarefa = tarefas.cadastrar(new TarefaRequest(pedido.categoriaId(),
      pedido.nome(), pedido.descricao(), pedido.prazo()), autenticacao);
    if (pedido.frequencia().equals("unica")) {
      execucoes.cadastrar(tarefa.id(), new ExecucaoTarefaRequest(pedido.prazo()), autenticacao);
    } else {
      var dia = pedido.prazo().toLocalDate();
      var semana = pedido.frequencia().equals("semanal") ? JsonNodeFactory.instance.arrayNode().add(
        List.of("segunda", "terca", "quarta", "quinta", "sexta", "sabado", "domingo")
          .get(dia.getDayOfWeek().getValue() - 1)) : null;
      var mes = pedido.frequencia().equals("mensal") ? JsonNodeFactory.instance.arrayNode().add(dia.getDayOfMonth()) : null;
      recorrencias.cadastrar(tarefa.id(), new RecorrenciaTarefaRequest(
        pedido.frequencia(), 1, semana, mes, dia, null), usuario);
    }
    return tarefa;
  }

  public record NovoLancamento(@NotBlank @Size(max = 150) String nome,
      @NotNull @Pattern(regexp = "receita|despesa") String tipo,
      @NotNull @Positive @Digits(integer = 13, fraction = 2) BigDecimal valor,
      @NotNull LocalDate data, @NotNull Boolean pago, @NotNull @Positive Integer categoriaId,
      @NotBlank @Size(max = 150) String categoria) {}

  @PostMapping("/lancamentos")
  @ResponseStatus(HttpStatus.CREATED)
  @Transactional
  public TransacaoFinanceiraResponse criarLancamento(@Valid @RequestBody NovoLancamento pedido,
      JwtAuthenticationToken autenticacao) {
    int usuario = acesso.exigir(autenticacao);
    var categoria = categoriasFinancas.buscarDoUsuario(pedido.categoriaId(), usuario);
    entityManager.refresh(categoria, LockModeType.PESSIMISTIC_WRITE);
    conferirCategoria(pedido.categoria(), categoria.getNome());
    boolean pago = pedido.pago();
    var lancamento = financas.cadastrar(new TransacaoFinanceiraRequest(pedido.categoriaId(), null, null,
      pedido.nome(), pedido.tipo(), pedido.valor(), pedido.data().withDayOfMonth(1),
      pago ? null : pedido.data(), null), autenticacao);
    if (!pago) return lancamento;
    financas.pagar(lancamento.id(), new PagarTransacaoRequest(pedido.data()), autenticacao);
    return financas.buscarPorId(lancamento.id(), autenticacao);
  }

  private static void conferirCategoria(String exibida, String atual) {
    if (!atual.equals(exibida)) {
      throw new RegraNegocioException(
        "A categoria mudou. Peça uma nova proposta antes de confirmar.", HttpStatus.CONFLICT
      );
    }
  }

  private Object consultar(int usuario, JwtAuthenticationToken autenticacao, String momentoMoradia) {
    var moradias = casas.buscarPorUserId(usuario).stream().limit(5).toList();
    return Map.of(
      "momentoMoradia", momentoMoradia,
      "imoveisConfirmados", "planejando a mudança".equals(momentoMoradia)
        ? imoveis.listarPorUsuario(usuario).stream()
          .filter(i -> i.dadosAnuncio() != null && i.dadosAnuncio().compartilharGora())
          .limit(15).map(i -> {
            var dados = new java.util.LinkedHashMap<String, Object>();
            dados.put("titulo", i.titulo());
            dados.put("localizacao", i.dadosAnuncio().localizacao());
            dados.put("modalidade", i.valorTipo());
            dados.put("valor", i.valor());
            dados.put("area", i.dadosAnuncio().area());
            dados.put("quartos", i.dadosAnuncio().quartos());
            dados.put("condominio", i.dadosAnuncio().condominio());
            dados.put("iptu", i.dadosAnuncio().iptu());
            dados.values().removeIf(java.util.Objects::isNull);
            return dados;
          }).toList() : java.util.List.of(),
      "receitas", receitas.buscarPorUserId(usuario).stream().limit(30)
        .map(r -> Map.of("nome", r.nome(), "tipo", r.tipo() == null ? "" : r.tipo())).toList(),
      "despensa", moradias.stream()
        .flatMap(casa -> estoque.buscarPorCasaId(casa.id()).stream())
        .limit(30).map(item -> Map.of("produto", produtos.buscarPorId(item.produtoId()).nome(),
          "quantidadeEmEstoque", item.quantidade())).toList(),
      "compras", Map.of("listas", moradias.stream().flatMap(casa -> compras.buscarPorCasaId(casa.id()).stream())
        .limit(20).map(lista -> Map.of("id", lista.id(), "nome", lista.nome())).toList()),
      "limpeza", Map.of(
        "atividades", moradias.stream().flatMap(casa -> limpezas.buscarPorCasaId(casa.id()).stream())
          .limit(20).map(l -> Map.of("nome", l.nome(), "proximaVez", l.proximaVez() == null ? "" : l.proximaVez().toString())).toList(),
        "comodos", moradias.stream().flatMap(casa -> comodos.buscarPorCasaId(casa.id()).stream())
          .limit(40).map(comodo -> Map.of("id", comodo.id(), "nome", comodo.nome())).toList()),
      "jornadas", jornadas.listarPorUsuario(usuario, autenticacao).stream().limit(20)
        .map(j -> Map.of("nome", j.nome(), "status", j.status() == null ? "" : j.status())).toList(),
      "rotina", consultarRotina(usuario, autenticacao),
      "financas", Map.of("resumo", financas.resumo(usuario, autenticacao),
        "categorias", categoriasFinancas.listarPorUsuario(usuario).stream()
          .map(c -> Map.of("id", c.id(), "nome", c.nome())).toList()),
      "metasMudanca", metas.listar(autenticacao).stream().limit(30)
        .map(m -> Map.of("nome", m.nome(), "alvo", m.alvo() == null ? "" : m.alvo().toString(), "data",
          m.data() == null ? "" : m.data().toString())).toList());
  }

  private Map<String, Object> consultarRotina(int usuario, JwtAuthenticationToken autenticacao) {
    var registros = tarefas.listarPorUsuario(usuario, autenticacao);
    var agenda = execucoes.listarPorUsuario(usuario, autenticacao);
    var tarefasComExecucao = new HashSet<Integer>();
    var ocupados = new HashSet<LocalDateTime>();
    for (var execucao : agenda) {
      tarefasComExecucao.add(execucao.tarefaId());
      if ("pendente".equals(execucao.status()) && execucao.dataPrevista() != null) {
        ocupados.add(execucao.dataPrevista());
      }
    }
    for (var tarefa : registros) {
      if (tarefa.prazo() != null && !tarefasComExecucao.contains(tarefa.id())) ocupados.add(tarefa.prazo());
    }
    var agora = LocalDateTime.now(FUSO);
    var horarios = registros.isEmpty() ? List.<String>of() : IntStream.range(0, 7)
      .mapToObj(agora.toLocalDate()::plusDays)
      .flatMap(dia -> IntStream.of(10, 15, 18).mapToObj(hora -> dia.atTime(hora, 0)))
      .filter(horario -> horario.isAfter(agora))
      .filter(horario -> ocupados.stream().noneMatch(tarefa ->
        tarefa.isAfter(horario.minusHours(1)) && tarefa.isBefore(horario.plusHours(1))))
      .limit(10).map(LocalDateTime::toString).toList();
    return Map.of(
      "temTarefas", !registros.isEmpty(),
      "tarefas", registros.stream().limit(30)
        .map(t -> Map.of("nome", t.nome(), "prazo", t.prazo() == null ? "" : t.prazo().toString())).toList(),
      "horariosSemTarefaRegistrada", horarios,
      "categorias", categorias.listarPorUsuario(usuario).stream()
        .map(c -> Map.of("id", c.id(), "nome", c.nome())).toList()
    );
  }
}
