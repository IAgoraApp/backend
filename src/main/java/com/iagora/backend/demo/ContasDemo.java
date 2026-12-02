package com.iagora.backend.demo;

import com.iagora.backend.modules.casa.casa.CasaService;
import com.iagora.backend.modules.casa.cozinha.compras.ComprasRequest;
import com.iagora.backend.modules.casa.cozinha.compras.ComprasService;
import com.iagora.backend.modules.casa.cozinha.compraItem.CompraItemRequest;
import com.iagora.backend.modules.casa.cozinha.compraItem.CompraItemService;
import com.iagora.backend.modules.casa.cozinha.estoqueItem.EstoqueItemRequest;
import com.iagora.backend.modules.casa.cozinha.estoqueItem.EstoqueItemService;
import com.iagora.backend.modules.casa.cozinha.produto.ProdutoService;
import com.iagora.backend.modules.casa.cozinha.receita.ReceitaService;
import com.iagora.backend.modules.casa.cozinha.receitaFavorita.ReceitaFavoritaService;
import com.iagora.backend.modules.casa.limpeza.comodo.ComodoRequest;
import com.iagora.backend.modules.casa.limpeza.comodo.ComodoService;
import com.iagora.backend.modules.casa.limpeza.limpeza.LimpezaRequest;
import com.iagora.backend.modules.casa.limpeza.limpeza.LimpezaService;
import com.iagora.backend.modules.casa.tarefa.categoriaTarefa.CategoriaTarefaRequest;
import com.iagora.backend.modules.casa.tarefa.categoriaTarefa.CategoriaTarefaService;
import com.iagora.backend.modules.casa.tarefa.execucaoTarefa.ExecucaoTarefaRequest;
import com.iagora.backend.modules.casa.tarefa.execucaoTarefa.ExecucaoTarefaService;
import com.iagora.backend.modules.casa.tarefa.tarefa.TarefaRequest;
import com.iagora.backend.modules.casa.tarefa.tarefa.TarefaService;
import com.iagora.backend.modules.financas.contaFinanceira.ContaFinanceiraRequest;
import com.iagora.backend.modules.financas.contaFinanceira.ContaFinanceiraService;
import com.iagora.backend.modules.financas.categoriaFinancas.CategoriaFinancasRequest;
import com.iagora.backend.modules.financas.categoriaFinancas.CategoriaFinancasService;
import com.iagora.backend.modules.financas.transacaoFinanceira.TransacaoFinanceiraRequest;
import com.iagora.backend.modules.financas.transacaoFinanceira.TransacaoFinanceiraService;
import com.iagora.backend.modules.financas.transacaoFinanceira.PagarTransacaoRequest;
import com.iagora.backend.modules.financas.metaFinanceira.MetaFinanceiraRequest;
import com.iagora.backend.modules.financas.metaFinanceira.MetaFinanceiraService;
import com.iagora.backend.modules.financas.orcamento.OrcamentoRequest;
import com.iagora.backend.modules.financas.orcamento.OrcamentoService;
import com.iagora.backend.modules.comercial.planoPublicacao.PlanoPublicacaoService;
import com.iagora.backend.modules.identidade.autenticacao.AuthService;
import com.iagora.backend.modules.identidade.autenticacao.CadastroRequest;
import com.iagora.backend.modules.identidade.autenticacao.UserRepository;
import com.iagora.backend.modules.identidade.perfil.PerfilRequest;
import com.iagora.backend.modules.identidade.perfil.PerfilService;
import com.iagora.backend.modules.marketplace.chatServico.ChatServicoRequest;
import com.iagora.backend.modules.marketplace.chatServico.ChatServicoService;
import com.iagora.backend.modules.marketplace.mensagem.Mensagem;
import com.iagora.backend.modules.marketplace.mensagem.MensagemRequest;
import com.iagora.backend.modules.marketplace.mensagem.MensagemService;
import com.iagora.backend.modules.marketplace.servicoContratado.ServicoContratadoRequest;
import com.iagora.backend.modules.marketplace.servicoContratado.ServicoContratadoService;
import com.iagora.backend.modules.marketplace.perfilEmpresa.PerfilEmpresaRequest;
import com.iagora.backend.modules.marketplace.perfilEmpresa.PerfilEmpresaService;
import com.iagora.backend.modules.marketplace.publicacaoServico.PublicacaoServicoRequest;
import com.iagora.backend.modules.marketplace.publicacaoServico.PublicacaoServicoService;
import com.iagora.backend.modules.marketplace.servico.ServicoRequest;
import com.iagora.backend.modules.marketplace.servico.ServicoService;
import com.iagora.backend.modules.preparacao.gastoPreparacao.GastoPreparacaoRequest;
import com.iagora.backend.modules.preparacao.gastoPreparacao.GastoPreparacaoService;
import com.iagora.backend.modules.preparacao.jornada.etapaJornada.EtapaJornadaRequest;
import com.iagora.backend.modules.preparacao.jornada.etapaJornada.EtapaJornadaService;
import com.iagora.backend.modules.preparacao.jornada.jornada.JornadaRequest;
import com.iagora.backend.modules.preparacao.jornada.jornada.JornadaService;
import com.iagora.backend.modules.preparacao.jornada.tarefaJornada.TarefaJornadaRequest;
import com.iagora.backend.modules.preparacao.jornada.tarefaJornada.TarefaJornadaService;
import com.iagora.backend.modules.preparacao.moradia.casaDesejada.CasaDesejadaRequest;
import com.iagora.backend.modules.preparacao.moradia.casaDesejada.CasaDesejadaService;
import com.iagora.backend.modules.preparacao.moradia.custoMoradia.CustoMoradiaRequest;
import com.iagora.backend.modules.preparacao.moradia.custoMoradia.CustoMoradiaService;
import com.iagora.backend.modules.preparacao.moradia.planoMoradia.PlanoMoradiaRequest;
import com.iagora.backend.modules.preparacao.moradia.planoMoradia.PlanoMoradiaService;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.UUID;
import java.util.function.IntConsumer;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

@Service
@Profile("!prod & !production")
public class ContasDemo {
    @jakarta.persistence.PersistenceContext
    private jakarta.persistence.EntityManager entityManager;
    public static final String EMAIL_A = "moradia@demo.iagora.example";
    public static final String EMAIL_B = "planejamento@demo.iagora.example";
    public static final String EMAIL_C = "empresa@demo.iagora.example";

    private final UserRepository usuarios;
    private final AuthService autenticacao;
    private final PerfilService perfis;
    private final CasaService casas;
    private final ComodoService comodos;
    private final LimpezaService limpezas;
    private final ProdutoService produtos;
    private final EstoqueItemService estoque;
    private final ComprasService compras;
    private final CompraItemService itensCompra;
    private final ReceitaService receitas;
    private final ReceitaFavoritaService favoritas;
    private final CategoriaTarefaService categoriasTarefa;
    private final TarefaService tarefas;
    private final ExecucaoTarefaService execucoes;
    private final ContaFinanceiraService contasFinanceiras;
    private final CategoriaFinancasService categoriasFinanceiras;
    private final TransacaoFinanceiraService transacoes;
    private final MetaFinanceiraService metasFinanceiras;
    private final OrcamentoService orcamentos;
    private final CasaDesejadaService imoveis;
    private final PlanoMoradiaService planos;
    private final CustoMoradiaService custos;
    private final GastoPreparacaoService gastos;
    private final JornadaService jornadas;
    private final EtapaJornadaService etapas;
    private final TarefaJornadaService tarefasJornada;
    private final PerfilEmpresaService empresas;
    private final ServicoService servicos;
    private final PlanoPublicacaoService planosPublicacao;
    private final PublicacaoServicoService publicacoes;
    private final ServicoContratadoService contratacoes;
    private final ChatServicoService chats;
    private final MensagemService mensagens;

    public ContasDemo(UserRepository usuarios, AuthService autenticacao, PerfilService perfis,
            CasaService casas, ComodoService comodos, LimpezaService limpezas, ProdutoService produtos,
            EstoqueItemService estoque, ComprasService compras, CompraItemService itensCompra,
            ReceitaService receitas, ReceitaFavoritaService favoritas, CategoriaTarefaService categoriasTarefa,
            TarefaService tarefas, ExecucaoTarefaService execucoes, ContaFinanceiraService contasFinanceiras,
            CategoriaFinancasService categoriasFinanceiras, TransacaoFinanceiraService transacoes,
            MetaFinanceiraService metasFinanceiras, OrcamentoService orcamentos, CasaDesejadaService imoveis,
            PlanoMoradiaService planos, CustoMoradiaService custos, GastoPreparacaoService gastos,
            JornadaService jornadas, EtapaJornadaService etapas, TarefaJornadaService tarefasJornada,
            PerfilEmpresaService empresas, ServicoService servicos,
            PlanoPublicacaoService planosPublicacao, PublicacaoServicoService publicacoes,
            ServicoContratadoService contratacoes, ChatServicoService chats, MensagemService mensagens) {
        this.usuarios = usuarios;
        this.autenticacao = autenticacao;
        this.perfis = perfis;
        this.casas = casas;
        this.comodos = comodos;
        this.limpezas = limpezas;
        this.produtos = produtos;
        this.estoque = estoque;
        this.compras = compras;
        this.itensCompra = itensCompra;
        this.receitas = receitas;
        this.favoritas = favoritas;
        this.categoriasTarefa = categoriasTarefa;
        this.tarefas = tarefas;
        this.execucoes = execucoes;
        this.contasFinanceiras = contasFinanceiras;
        this.categoriasFinanceiras = categoriasFinanceiras;
        this.transacoes = transacoes;
        this.metasFinanceiras = metasFinanceiras;
        this.orcamentos = orcamentos;
        this.imoveis = imoveis;
        this.planos = planos;
        this.custos = custos;
        this.gastos = gastos;
        this.jornadas = jornadas;
        this.etapas = etapas;
        this.tarefasJornada = tarefasJornada;
        this.empresas = empresas;
        this.servicos = servicos;
        this.planosPublicacao = planosPublicacao;
        this.publicacoes = publicacoes;
        this.contratacoes = contratacoes;
        this.chats = chats;
        this.mensagens = mensagens;
    }

    public void popular(String senhaA, String senhaB, String senhaC) {
        criarConta(EMAIL_A, senhaA, 1, this::popularMoradia);
        criarConta(EMAIL_B, senhaB, 1, this::popularPlanejamento);
        criarConta(EMAIL_C, senhaC, 2, this::popularEmpresa);
        criarConta("catalogo@demo.iagora.example", senhaC, 2, this::popularCatalogo);
        usuarios.findByEmailIgnoreCase(EMAIL_A).ifPresent(usuario -> {
            completarCasaDemo(usuario.getId());
            completarRotina(usuario.getId());
            int casa = casas.buscarPorUserId(usuario.getId()).getFirst().id();
            completarAmbientes(casa);
            completarCompras(casa, "Reposição da semana", "Pão de forma", "Iogurte", "Queijo minas", "Maçã", "Cenoura", "Limão", "Frango");
            completarCompras(casa, "Produtos da casa", "Sacos de lixo", "Pano de microfibra", "Desinfetante", "Sabão em pó", "Papel toalha");
            completarCompras(casa, "Almoço de fim de ano", "Batata", "Azeite", "Farofa", "Suco de uva", "Uvas", "Chocolate");
            var receitasSalvas = favoritas.listar(usuario.getId());
            receitas.listar().stream().limit(6)
                .filter(receita -> receitasSalvas.stream().noneMatch(salva -> salva.id().equals(receita.id())))
                .forEach(receita -> favoritas.cadastrar(usuario.getId(), receita.id()));
            completarEstoque(casa);
            completarFinancas(usuario.getId());
            popularConteudoPreparacao(usuario.getId());
        });
        usuarios.findByEmailIgnoreCase(EMAIL_B)
            .ifPresent(usuario -> popularConteudoPreparacao(usuario.getId()));
        usuarios.findByEmailIgnoreCase(EMAIL_C).ifPresent(usuario -> {
            completarEmpresa(usuario.getId());
            completarAtendimentos(usuario.getId());
        });
    }

    private void criarConta(String email, String senha, int tipo, IntConsumer popular) {
        if (usuarios.findByEmailIgnoreCase(email).isPresent()) return;
        String senhaInterna = senha.isBlank() ? UUID.randomUUID().toString() : senha;
        if (senhaInterna.length() < 12 || senhaInterna.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new IllegalArgumentException("Use senhas demo com pelo menos 12 caracteres e até 72 bytes");
        }
        int id = autenticacao.cadastrar(new CadastroRequest(email, senhaInterna, tipo)).id();
        usuarios.findById(id).orElseThrow().confirmarEmail();
        popular.accept(id);
    }

    private void popularMoradia(int usuario) {
        int perfil = perfis.buscarPorUserId(usuario).id();
        perfis.completarDadosPessoais(perfil, "Júlia de Demonstração", "52998224725", LocalDate.of(1997, 1, 1));
        perfis.atualizar(perfil, new PerfilRequest("Júlia (demo)", null, 1, null));
        int casa = casas.buscarPorUserId(usuario).getFirst().id();
        int cozinha = comodos.cadastrar(new ComodoRequest(casa, "Cozinha", "cozinha", "Cozinha do apartamento")).id();
        int quarto = comodos.cadastrar(new ComodoRequest(casa, "Quarto", "quarto", "Quarto principal")).id();
        comodos.cadastrar(new ComodoRequest(casa, "Banheiro", "banheiro", "Banheiro do apartamento"));
        comodos.cadastrar(new ComodoRequest(casa, "Sala", "sala", "Sala de estar e refeições"));
        limpezas.cadastrar(new LimpezaRequest(cozinha, "Higienizar a bancada", "Limpar após preparar as refeições", LocalDate.now()));
        limpezas.cadastrar(new LimpezaRequest(quarto, "Trocar a roupa de cama", "Separar lençóis limpos", LocalDate.now().plusDays(3)));
        var produto = produtos.buscarPorNome("Arroz integral").getFirst();
        estoque.cadastrar(new EstoqueItemRequest(casa, produto.id(), BigDecimal.ONE));
        completarEstoque(casa);
        int lista = compras.cadastrar(new ComprasRequest(casa, "Reposição da semana")).id();
        itensCompra.cadastrar(lista, new CompraItemRequest(null, "Banana prata", 6, null));
        receitas.listar().stream().filter(receita -> "Omelete de tomate para uma pessoa".equals(receita.nome()))
            .findFirst().ifPresent(receita -> favoritas.cadastrar(usuario, receita.id()));
        int categoria = categoriasTarefa.cadastrar(new CategoriaTarefaRequest("Casa", null, null, null), usuario).id();
        var tarefa = tarefas.cadastrar(new TarefaRequest(categoria, "Separar recicláveis", null, LocalDate.now().atTime(18, 0)), usuario);
        execucoes.cadastrar(tarefa.id(), new ExecucaoTarefaRequest(tarefa.prazo()), usuario);
        var tarefa2 = tarefas.cadastrar(new TarefaRequest(categoria, "Planejar as refeições da semana", null, LocalDate.now().plusDays(1).atTime(19, 0)), usuario);
        execucoes.cadastrar(tarefa2.id(), new ExecucaoTarefaRequest(tarefa2.prazo()), usuario);
        contasFinanceiras.cadastrar(new ContaFinanceiraRequest("Carteira", "corrente", BigDecimal.valueOf(350), null), usuario);
        completarFinancas(usuario);
        popularConteudoPreparacao(usuario);
    }

    private void completarEstoque(int casa) {
        var estoqueAtual = estoque.buscarPorCasaId(casa);
        String[][] itens = {
            {"Arroz integral", "1.5"}, {"Grão-de-bico seco", "0.5"}, {"Ovos brancos", "10"},
            {"Tomate italiano", "4"}, {"Aveia em flocos", "0.75"}, {"Banana prata", "6"},
            {"Detergente neutro", "2"}, {"Sabão líquido para roupas", "1"}, {"Leite integral", "2"},
            {"Café moído", "0.5"}, {"Macarrão", "2"}, {"Feijão carioca", "1"},
            {"Óleo de soja", "1"}, {"Papel higiênico", "8"}, {"Esponja multiuso", "2"}
        };
        for (var item : itens) {
            produtos.buscarPorNome(item[0]).stream().findFirst()
                .filter(produto -> estoqueAtual.stream().noneMatch(registro -> registro.produtoId().equals(produto.id())))
                .ifPresent(produto -> estoque.cadastrar(new EstoqueItemRequest(casa, produto.id(), new BigDecimal(item[1]))));
        }
    }

    private void completarFinancas(int usuario) {
        var contas = contasFinanceiras.listarPorUsuario(usuario);
        var conta = contas.stream().filter(item -> item.nome().equals("Carteira")).findFirst()
            .orElseGet(() -> contasFinanceiras.cadastrar(new ContaFinanceiraRequest("Carteira", "corrente", new BigDecimal("350.00"), null), usuario));
        if (contas.stream().noneMatch(item -> item.nome().equals("Conta digital")))
            contasFinanceiras.cadastrar(new ContaFinanceiraRequest("Conta digital", "poupanca", new BigDecimal("1250.00"), null), usuario);
        String[][] categorias = {{"Moradia", "#6C63FF", "home"}, {"Alimentação", "#F59E0B", "utensils"},
            {"Contas da casa", "#0EA5E9", "bolt"}, {"Transporte", "#14B8A6", "car"},
            {"Saúde", "#EF4444", "heart"}, {"Lazer", "#EC4899", "sparkles"}, {"Renda", "#22C55E", "wallet"}};
        var categoriasExistentes = categoriasFinanceiras.listarPorUsuario(usuario);
        java.util.Map<String, Integer> ids = new java.util.HashMap<>();
        for (var existente : categoriasExistentes) ids.put(existente.nome(), existente.id());
        for (String[] dados : categorias) {
            if (!ids.containsKey(dados[0])) ids.put(dados[0], categoriasFinanceiras
                .cadastrar(new CategoriaFinancasRequest(dados[0], dados[1], dados[2], null), usuario).id());
        }

        LocalDate novembro = LocalDate.now().minusMonths(1).withDayOfMonth(1);
        LocalDate dezembro = LocalDate.now().withDayOfMonth(1);
        lancar(usuario, conta.id(), ids.get("Renda"), "Salário de novembro", "receita", "4200.00", novembro.withDayOfMonth(5), true);
        lancar(usuario, conta.id(), ids.get("Moradia"), "Aluguel de novembro", "despesa", "1450.00", novembro.withDayOfMonth(5), true);
        lancar(usuario, conta.id(), ids.get("Contas da casa"), "Condomínio", "despesa", "320.00", novembro.withDayOfMonth(8), true);
        lancar(usuario, conta.id(), ids.get("Alimentação"), "Mercado da semana", "despesa", "386.45", novembro.withDayOfMonth(10), true);
        lancar(usuario, conta.id(), ids.get("Contas da casa"), "Energia elétrica", "despesa", "118.70", novembro.withDayOfMonth(12), true);
        lancar(usuario, conta.id(), ids.get("Transporte"), "Bilhete e aplicativo", "despesa", "196.00", novembro.withDayOfMonth(16), true);
        lancar(usuario, conta.id(), ids.get("Saúde"), "Farmácia", "despesa", "74.90", novembro.withDayOfMonth(21), true);
        lancar(usuario, conta.id(), ids.get("Lazer"), "Cinema e jantar", "despesa", "132.00", novembro.withDayOfMonth(25), true);
        lancar(usuario, conta.id(), ids.get("Renda"), "Salário de dezembro", "receita", "4200.00", dezembro.withDayOfMonth(1), true);
        lancar(usuario, conta.id(), ids.get("Moradia"), "Aluguel de dezembro", "despesa", "1450.00", dezembro.withDayOfMonth(1), true);
        lancar(usuario, conta.id(), ids.get("Alimentação"), "Compra grande do mês", "despesa", "524.80", dezembro.withDayOfMonth(2), true);
        lancar(usuario, conta.id(), ids.get("Contas da casa"), "Internet residencial", "despesa", "109.90", dezembro.withDayOfMonth(5), false);
        lancar(usuario, conta.id(), ids.get("Contas da casa"), "Condomínio de dezembro", "despesa", "320.00", dezembro.withDayOfMonth(8), false);
        lancar(usuario, conta.id(), ids.get("Contas da casa"), "Energia elétrica de dezembro", "despesa", "126.40", dezembro.withDayOfMonth(12), false);
        lancar(usuario, conta.id(), ids.get("Transporte"), "Recarga de transporte", "despesa", "180.00", dezembro.withDayOfMonth(15), false);
        lancar(usuario, conta.id(), ids.get("Alimentação"), "Feira da segunda quinzena", "despesa", "310.00", dezembro.withDayOfMonth(18), false);
        lancar(usuario, conta.id(), ids.get("Lazer"), "Viagem de fim de ano", "despesa", "480.00", dezembro.withDayOfMonth(27), false);
        var metas = metasFinanceiras.listarPorUsuario(usuario);
        if (metas.stream().noneMatch(item -> item.nome().equals("Reserva de emergência")))
            metasFinanceiras.cadastrar(new MetaFinanceiraRequest("Reserva de emergência", new BigDecimal("1850.00"), new BigDecimal("6000.00"), LocalDate.now().plusMonths(8), null), usuario);
        for (var limite : new Object[][] {{"Moradia", "1800.00"}, {"Alimentação", "1100.00"}, {"Contas da casa", "650.00"}}) {
            String nome = (String) limite[0];
            if (orcamentos.listarPorUsuario(usuario).stream().noneMatch(item -> item.categoriaId().equals(ids.get(nome)) && item.mes().equals(dezembro)))
                orcamentos.cadastrar(new OrcamentoRequest(ids.get(nome), dezembro, new BigDecimal((String) limite[1]), null), usuario);
        }
    }

    private void lancar(int usuario, int conta, int categoria, String descricao, String tipo, String valor, LocalDate data, boolean pago) {
        var existente = transacoes.listarPorUsuario(usuario).stream().filter(item -> item.descricao().equals(descricao) && item.competencia().equals(data)).findFirst();
        if (existente.isPresent()) return;
        var item = transacoes.cadastrar(new TransacaoFinanceiraRequest(categoria, conta, null, descricao, tipo, new BigDecimal(valor), data, data, null), usuario);
        if (pago) transacoes.pagar(item.id(), usuario, new PagarTransacaoRequest(data));
    }

    private void popularPlanejamento(int usuario) {
        int perfil = perfis.buscarPorUserId(usuario).id();
        perfis.completarDadosPessoais(perfil, "Rafael de Demonstração", "11144477735", LocalDate.of(1998, 1, 1));
        perfis.atualizar(perfil, new PerfilRequest("Rafael (demo)", null, 2, null));
        popularConteudoPreparacao(usuario);
    }

    private void popularConteudoPreparacao(int usuario) {
        var imoveisAtuais = imoveis.listarPorUsuario(usuario);
        var studio = imoveisAtuais.stream().filter(item -> item.titulo().equals("Studio perto do trabalho"))
            .findFirst().orElseGet(() -> imoveis.cadastrar(new CasaDesejadaRequest(null,
                "Studio perto do trabalho", "Opção de um dormitório com acesso a transporte",
                "Apartamento", BigDecimal.valueOf(1250), "mensal", "sem-moveis", null, null), usuario));
        if (imoveisAtuais.stream().noneMatch(item -> item.titulo().equals("Apartamento com varanda")))
            imoveis.cadastrar(new CasaDesejadaRequest(null, "Apartamento com varanda",
                "Alternativa com espaço para trabalhar e receber visitas", "Apartamento", BigDecimal.valueOf(1580),
                "mensal", "sem-moveis", null, null), usuario);
        LocalDate mudanca = LocalDate.now().plusMonths(4);
        if (planos.listarPorUsuario(usuario).stream().noneMatch(item -> item.nome().equals("Mudança em quatro meses"))) {
            int plano = planos.cadastrar(new PlanoMoradiaRequest("Mudança em quatro meses",
                BigDecimal.valueOf(4200), BigDecimal.valueOf(2100), mudanca, studio.id(), null), usuario).id();
            custos.cadastrar(plano, new CustoMoradiaRequest("Frete", "transporte", "inicial", BigDecimal.valueOf(400)), usuario);
            gastos.cadastrar(new GastoPreparacaoRequest("Transporte mensal", BigDecimal.valueOf(180),
                "fixo", "continua", null, "transporte"), usuario);
        }
        if (jornadas.listarPorUsuario(usuario).stream().noneMatch(item -> item.nome().equals("Guia da primeira mudança"))) {
            int jornada = jornadas.cadastrar(new JornadaRequest("Guia da primeira mudança",
                "Checklist guiado para preparar a mudança e os primeiros dias na casa.", null), usuario).id();
            int etapa = etapas.cadastrar(jornada, new EtapaJornadaRequest("Pesquisar imóveis",
                "Comparar localização e custo", "moradia", 1, mudanca.minusWeeks(3), null), usuario).id();
            tarefasJornada.cadastrar(etapa, new TarefaJornadaRequest("Comparar três imóveis", null, 1), usuario);
            tarefasJornada.cadastrar(etapa, new TarefaJornadaRequest("Separar documentos para a locação", null, 2), usuario);
        }
    }

    private void completarCasaDemo(int usuario) {
        var casa = casas.buscarPorUserId(usuario).getFirst();
        var existentes = comodos.buscarPorCasaId(casa.id());
        var quarto = existentes.stream().filter(item -> item.nome().equals("Quarto")).findFirst();
        if (quarto.isPresent() && limpezas.buscarPorCasaId(casa.id()).stream()
                .noneMatch(item -> item.nome().equals("Trocar a roupa de cama"))) {
            limpezas.cadastrar(new LimpezaRequest(quarto.get().id(), "Trocar a roupa de cama",
                "Separar lençóis limpos", LocalDate.now().plusDays(3)));
        }
        if (tarefas.listarPorUsuario(usuario).stream()
                .noneMatch(item -> item.nome().equals("Planejar as refeições da semana"))) {
            var categoria = categoriasTarefa.listarPorUsuario(usuario).stream().findFirst()
                .orElseGet(() -> categoriasTarefa.cadastrar(new CategoriaTarefaRequest("Casa", null, null, null), usuario));
            var tarefa = tarefas.cadastrar(new TarefaRequest(categoria.id(), "Planejar as refeições da semana",
                null, LocalDate.now().plusDays(1).atTime(19, 0)), usuario);
            execucoes.cadastrar(tarefa.id(), new ExecucaoTarefaRequest(tarefa.prazo()), usuario);
        }
    }

    private record Compromisso(String nome, String detalhe, int dias, int hora) {}

    private void completarRotina(int usuario) {
        var grupos = java.util.Map.of(
            "Casa", java.util.List.of(
                new Compromisso("Lavar toalhas", "Separar as toalhas claras antes de lavar.", -12, 10),
                new Compromisso("Descongelar o freezer", "Guardar os congelados na bolsa térmica.", -5, 16),
                new Compromisso("Regar as plantas da varanda", "Conferir se a terra ainda está úmida.", 0, 8),
                new Compromisso("Limpar o filtro da máquina", "Deixar um pano perto da saída de água.", 4, 11),
                new Compromisso("Organizar o armário da sala", "Separar objetos para doação.", 12, 15)),
            "Alimentação", java.util.List.of(
                new Compromisso("Preparar marmitas", "Congelar três porções para o trabalho.", -8, 18),
                new Compromisso("Comprar legumes na feira", "Priorizar o que estiver na estação.", -2, 9),
                new Compromisso("Conferir validade da despensa", "Deixar os pacotes abertos na frente.", 1, 19),
                new Compromisso("Fazer almoço para visitas", "Preparar quatro porções.", 9, 12),
                new Compromisso("Montar a lista para a ceia", "Confirmar o prato que cada pessoa vai levar.", 16, 18)),
            "Finanças", java.util.List.of(
                new Compromisso("Conferir o extrato do mês", "Comparar o extrato com os lançamentos.", -10, 20),
                new Compromisso("Guardar os comprovantes do aluguel", "Organizar os arquivos por mês.", -3, 20),
                new Compromisso("Revisar assinaturas", "Conferir quais serviços foram usados.", 2, 19),
                new Compromisso("Separar dinheiro para a reserva", "Revisar o orçamento antes de transferir.", 10, 18),
                new Compromisso("Fechar o orçamento de dezembro", "Conferir mercado, transporte e contas da casa.", 28, 20)),
            "Pessoal", java.util.List.of(
                new Compromisso("Buscar encomenda na portaria", "Levar o código de retirada.", -14, 18),
                new Compromisso("Atualizar endereço de entrega", "Revisar os aplicativos de compras.", -7, 19),
                new Compromisso("Separar livros para doação", "Guardar os livros na caixa do corredor.", 3, 16),
                new Compromisso("Marcar revisão da bicicleta", "Pedir orçamento para freios e corrente.", 7, 17),
                new Compromisso("Preparar a mala de fim de ano", "Conferir carregador e documentos.", 22, 19)));
        var categorias = categoriasTarefa.listarPorUsuario(usuario);
        var existentes = tarefas.listarPorUsuario(usuario);
        var hoje = LocalDate.now();
        for (var grupo : grupos.entrySet()) {
            var categoria = categorias.stream().filter(item -> grupo.getKey().equals(item.nome())).findFirst()
                .orElseGet(() -> categoriasTarefa.cadastrar(new CategoriaTarefaRequest(grupo.getKey(), null, null, null), usuario));
            for (var compromisso : grupo.getValue()) {
                if (existentes.stream().anyMatch(item -> compromisso.nome().equals(item.nome()))) continue;
                var prazo = hoje.plusDays(compromisso.dias()).atTime(compromisso.hora(), 0);
                var tarefa = tarefas.cadastrar(new TarefaRequest(categoria.id(), compromisso.nome(), compromisso.detalhe(), prazo), usuario);
                var agenda = execucoes.cadastrar(tarefa.id(), new ExecucaoTarefaRequest(prazo), usuario);
                if (compromisso.dias() < 0) execucoes.concluir(agenda.id(), usuario);
            }
        }
    }

    private void completarAmbientes(int casa) {
        String[][] ambientes = {
            {"Cozinha", "cozinha", "Limpar o fogão", "Lavar as grades e limpar os respingos."},
            {"Quarto", "quarto", "Organizar o guarda-roupa", "Guardar as roupas limpas e separar doações."},
            {"Banheiro", "banheiro", "Limpar o box", "Secar o vidro e conferir o ralo."},
            {"Sala", "sala", "Aspirar sofá e tapete", "Retirar as almofadas antes de aspirar."},
            {"Lavanderia", "lavanderia", "Limpar o tanque", "Guardar os produtos no armário."},
            {"Varanda", "outro", "Varrer a varanda", "Recolher folhas dos vasos."},
            {"Escritório", "outro", "Limpar mesa e monitor", "Organizar cabos e papéis."}
        };
        var comodosAtuais = comodos.buscarPorCasaId(casa);
        var limpezasAtuais = limpezas.buscarPorCasaId(casa);
        for (int i = 0; i < ambientes.length; i++) {
            var dados = ambientes[i];
            var comodo = comodosAtuais.stream().filter(item -> dados[0].equals(item.nome())).findFirst()
                .orElseGet(() -> comodos.cadastrar(new ComodoRequest(casa, dados[0], dados[1], dados[0] + " do apartamento")));
            if (limpezasAtuais.stream().noneMatch(item -> dados[2].equals(item.nome()))) {
                limpezas.cadastrar(new LimpezaRequest(comodo.id(), dados[2], dados[3], LocalDate.now().plusDays(i)));
            }
        }
    }

    private void completarCompras(int casa, String nome, String... itens) {
        var lista = compras.buscarPorCasaId(casa).stream().filter(item -> nome.equals(item.nome())).findFirst()
            .orElseGet(() -> compras.cadastrar(new ComprasRequest(casa, nome)));
        var existentes = itensCompra.listar(lista.id());
        for (String item : itens) {
            if (existentes.stream().noneMatch(registro -> item.equals(registro.nomeItem()))) {
                itensCompra.cadastrar(lista.id(), new CompraItemRequest(null, item, 1, null));
            }
        }
    }

    private void popularCatalogo(int usuario) {
        var empresa = empresas.cadastrar(new PerfilEmpresaRequest(null, "[Demo] Serviços da Casa", null,
            "Conta fictícia do catálogo de demonstração.", "manutencao", null, null, "1134567890",
            null, null, "catalogo@demo.iagora.example", null), usuario);
        empresas.enviarValidacao(usuario);
        entityManager.flush();
        empresas.aprovar(empresa.id());
        int vitrine = planosPublicacao.listar().stream()
            .filter(plano -> "Vitrine".equals(plano.nome()) && plano.preco().signum() == 0)
            .findFirst().orElseThrow().id();
        publicarExemplo(usuario, vitrine, "Limpeza de apartamento", "limpeza", 150);
        publicarExemplo(usuario, vitrine, "Instalação de luminária", "instalacoes", 95);
        publicarExemplo(usuario, vitrine, "Pequena mudança residencial", "mudancas", 300);
    }

    private void publicarExemplo(int usuario, int vitrine, String nome, String categoria, int valor) {
        var servico = servicos.cadastrar(new ServicoRequest(null, "[Demo] " + nome,
            "Serviço fictício para demonstrar o catálogo e a contratação simulada.", null, categoria,
            BigDecimal.valueOf(valor), "fixo", null), usuario);
        servicos.enviarValidacao(servico.id(), usuario);
        entityManager.flush();
        servicos.aprovar(servico.id());
        entityManager.flush();
        publicacoes.cadastrar(servico.id(), new PublicacaoServicoRequest(vitrine), usuario);
    }

    private record Atendimento(String servico, String pedido, int dias, String status) {}

    private void completarAtendimentos(int empresa) {
        var carteira = servicos.meusServicos(empresa);
        var existentes = contratacoes.recebidas(empresa);
        int julia = usuarios.findByEmailIgnoreCase(EMAIL_A).orElseThrow().getId();
        int rafael = usuarios.findByEmailIgnoreCase(EMAIL_B).orElseThrow().getId();
        String limpeza = "Limpeza de apartamento compacto";
        String cozinha = "Organização de cozinha e despensa";
        String montagem = "Montagem de móveis essenciais";
        String reparos = "Pequenos reparos residenciais";
        var atendimentos = java.util.List.of(
            new Atendimento(limpeza, "Faxina antes de receber a família", -27, "concluido"),
            new Atendimento(montagem, "Montagem da mesa e duas cadeiras", -23, "concluido"),
            new Atendimento(cozinha, "Organizar potes e separar alimentos abertos", -19, "concluido"),
            new Atendimento(reparos, "Fixar a prateleira do corredor", -16, "concluido"),
            new Atendimento(limpeza, "Limpeza após pintar o quarto", -13, "concluido"),
            new Atendimento(reparos, "Regular a porta do armário", -8, "concluido"),
            new Atendimento(montagem, "Montar a estante do escritório", -5, "cancelado"),
            new Atendimento(cozinha, "Reorganizar a despensa antes da ceia", 0, "em_andamento"),
            new Atendimento(limpeza, "Faxina de manutenção da sala e do quarto", 1, "aceito"),
            new Atendimento(reparos, "Ajustar dobradiças da cozinha", 3, "aceito"),
            new Atendimento(montagem, "Montar o rack da sala", 5, "aceito"),
            new Atendimento(limpeza, "Preparar o apartamento para as visitas", 8, "aceito"),
            new Atendimento(cozinha, "Separar utensílios e organizar a bancada", 10, "pendente"),
            new Atendimento(reparos, "Conferir puxadores soltos na cozinha", 12, "pendente"));
        var hoje = LocalDate.now();
        for (int i = 0; i < atendimentos.size(); i++) {
            var atendimento = atendimentos.get(i);
            if (existentes.stream().anyMatch(item -> atendimento.pedido().equals(item.descricao()))) continue;
            var servico = carteira.stream().filter(item -> atendimento.servico().equals(item.titulo()))
                .filter(item -> Boolean.TRUE.equals(item.ativo()) && "publicado".equals(item.statusPublicacao()))
                .findFirst();
            if (servico.isEmpty()) continue;
            int cliente = i % 2 == 0 ? julia : rafael;
            var agendamento = hoje.plusDays(atendimento.dias()).atTime(i % 2 == 0 ? 10 : 15, 0);
            var abertura = hoje.plusDays(Math.min(0, atendimento.dias() - 2)).atTime(9, 0);
            var pedido = contratacoes.contratar(servico.get().id(),
                new ServicoContratadoRequest(null, atendimento.pedido(), agendamento, null, null), cliente);
            var registro = contratacoes.buscar(pedido.id());
            registro.setDataContratacao(abertura);
            registro.exigirPagamentoPlataforma(false);
            entityManager.flush();

            var chat = chats.cadastrar(new ChatServicoRequest(null, pedido.id()), cliente);
            adicionarMensagemDemo(chat.id(), cliente, "Olá! Preciso de ajuda com este serviço: " + atendimento.pedido() + ".", abertura);
            if (!"pendente".equals(atendimento.status())) {
                adicionarMensagemDemo(chat.id(), empresa, "Olá! Temos disponibilidade no horário que você sugeriu. Podemos combinar o acesso pela portaria?", abertura.plusMinutes(35));
                adicionarMensagemDemo(chat.id(), cliente, "Sim, vou deixar a entrada avisada na portaria.", abertura.plusMinutes(50));
                mensagens.ler(chat.id(), empresa);
            }
            switch (atendimento.status()) {
                case "cancelado" -> {
                    contratacoes.cancelar(pedido.id(), cliente);
                    adicionarMensagemDemo(chat.id(), cliente, "A entrega foi adiada. Vou remarcar quando tiver a nova data.", abertura.plusHours(2));
                }
                case "aceito", "em_andamento", "concluido" -> {
                    contratacoes.aceitar(pedido.id(), empresa);
                    // Cada transição recarrega o pedido do banco antes de validar o status.
                    if (!"aceito".equals(atendimento.status())) {
                        entityManager.flush();
                        contratacoes.iniciar(pedido.id(), empresa);
                    }
                    if ("concluido".equals(atendimento.status())) {
                        entityManager.flush();
                        contratacoes.concluir(pedido.id(), empresa);
                        registro.setDataConclusao(agendamento.plusHours(2));
                        adicionarMensagemDemo(chat.id(), cliente, "Obrigada pelo atendimento! Ficou tudo certo por aqui.", agendamento.plusHours(3));
                        mensagens.ler(chat.id(), empresa);
                    }
                }
                default -> { }
            }
        }
    }

    private void adicionarMensagemDemo(int chat, int autor, String texto, java.time.LocalDateTime data) {
        var mensagem = mensagens.cadastrar(chat, new MensagemRequest(texto), autor);
        entityManager.find(Mensagem.class, mensagem.id()).setData(data);
        entityManager.flush();
    }

    private void popularEmpresa(int usuario) {
        empresas.cadastrar(new PerfilEmpresaRequest(null, "Casa em Ordem (demo)", "12ABC34501DE35",
            "Empresa fictícia de organização doméstica e limpeza.", "limpeza", null, null, "(11) 2345-6789",
            null, null, EMAIL_C, null), usuario);
        empresas.enviarValidacao(usuario);
        completarEmpresa(usuario);
    }

    private void completarEmpresa(int usuario) {
        var empresa = empresas.buscarDoUsuario(usuario);
        if (!empresa.getValidado()) {
            if (!"pendente".equals(empresa.getStatusValidacao())) empresas.enviarValidacao(usuario);
            entityManager.flush();
            empresas.aprovar(empresa.getId());
        }
        int vitrine = planosPublicacao.listar().stream()
            .filter(plano -> "Vitrine".equals(plano.nome()) && plano.preco().signum() == 0)
            .findFirst().orElseThrow().id();
        String[][] servicosDemo = {
            {"Limpeza de apartamento compacto", "limpeza", "150"},
            {"Organização de cozinha e despensa", "organizacao", "190"},
            {"Montagem de móveis essenciais", "montagem", "220"},
            {"Pequenos reparos residenciais", "manutencao", "130"}
        };
        var existentes = servicos.meusServicos(usuario);
        for (String[] dados : servicosDemo) {
            var existente = existentes.stream().filter(item -> item.titulo().equals(dados[0])).findFirst();
            if (existente.isPresent()) {
                if (!"publicado".equals(existente.get().statusPublicacao())) {
                    servicos.enviarValidacao(existente.get().id(), usuario);
                    entityManager.flush();
                    servicos.aprovar(existente.get().id());
                    entityManager.flush();
                    publicacoes.cadastrar(existente.get().id(), new PublicacaoServicoRequest(vitrine), usuario);
                }
                continue;
            }
            var servico = servicos.cadastrar(new ServicoRequest(null, dados[0],
                "Atendimento demonstrativo da Casa em Ordem, com agendamento e orçamento simulados.", null,
                dados[1], new BigDecimal(dados[2]), "fixo", null), usuario);
            servicos.enviarValidacao(servico.id(), usuario);
            entityManager.flush();
            servicos.aprovar(servico.id());
            entityManager.flush();
            publicacoes.cadastrar(servico.id(), new PublicacaoServicoRequest(vitrine), usuario);
        }
    }
}
