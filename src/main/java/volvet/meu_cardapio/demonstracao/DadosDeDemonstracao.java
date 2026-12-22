package volvet.meu_cardapio.demonstracao;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentarRepository;
import volvet.meu_cardapio.categoria.CategoriaRepository;
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;
import volvet.meu_cardapio.ingrediente.IngredienteFormulario;
import volvet.meu_cardapio.ingrediente.IngredienteRepository;
import volvet.meu_cardapio.ingrediente.IngredienteService;
import volvet.meu_cardapio.ocasiao.OcasiaoRepository;
import volvet.meu_cardapio.receita.Dificuldade;
import volvet.meu_cardapio.receita.ItemReceitaFormulario;
import volvet.meu_cardapio.receita.ReceitaFormulario;
import volvet.meu_cardapio.receita.ReceitaService;
import volvet.meu_cardapio.unidade.UnidadeMedidaRepository;
import volvet.meu_cardapio.usuario.CadastroFormulario;
import volvet.meu_cardapio.usuario.UsuarioRepository;
import volvet.meu_cardapio.usuario.UsuarioService;

/**
 * Dados de demonstração: quatro usuários fictícios e as receitas de cada um,
 * para a aplicação não começar vazia enquanto se estuda ou se testa.
 *
 * COMO LIGAR: informe uma senha no application-local.properties e suba a
 * aplicação:
 *
 * meu-cardapio.demonstracao.senha=uma-senha-de-8-ou-mais
 *
 * Os quatro usuários são criados com essa senha. Sem a propriedade (o padrão),
 * nada é criado. Não existe senha de demonstração fixa no código: como o
 * projeto é público, ela seria conhecida por todos.
 *
 * COMO FUNCIONA: a rotina roda quando a aplicação sobe e só age uma vez (se o
 * primeiro usuário de demonstração já existir, ela não faz nada). Tudo é
 * criado pelos mesmos serviços das telas (UsuarioService, ReceitaService), e
 * não por SQL: assim as senhas são gravadas como hash e todas as regras de
 * negócio são respeitadas. Os ingredientes que ainda não estiverem no catálogo
 * são cadastrados.
 *
 * NÃO USE EM PRODUÇÃO: são contas com senha conhecida por quem instalou.
 * Todos os nomes e e-mails são fictícios (domínio exemplo.com).
 */
@Component
public class DadosDeDemonstracao implements ApplicationRunner {

	private static final Logger log = LoggerFactory.getLogger(DadosDeDemonstracao.class);

	static final String EMAIL_MARIANA = "mariana@exemplo.com";
	static final String EMAIL_RAFAEL = "rafael@exemplo.com";
	static final String EMAIL_JOANA = "joana@exemplo.com";
	static final String EMAIL_LUCAS = "lucas@exemplo.com";

	private final UsuarioService usuarioService;
	private final UsuarioRepository usuarioRepository;
	private final ReceitaService receitaService;
	private final IngredienteService ingredienteService;
	private final IngredienteRepository ingredienteRepository;
	private final CategoriaRepository categoriaRepository;
	private final OcasiaoRepository ocasiaoRepository;
	private final CaracteristicaAlimentarRepository caracteristicaRepository;
	private final UnidadeMedidaRepository unidadeRepository;
	private final String senhaConfigurada;

	/** Nome (em minúsculas) -> id, de cada cadastro de referência. Montados ao carregar. */
	private Map<String, Long> categorias;
	private Map<String, Long> ocasioes;
	private Map<String, Long> caracteristicas;
	private Map<String, Long> unidades;
	private Map<String, Long> ingredientes;

	private int receitasPublicadas;

	public DadosDeDemonstracao(UsuarioService usuarioService, UsuarioRepository usuarioRepository,
			ReceitaService receitaService, IngredienteService ingredienteService,
			IngredienteRepository ingredienteRepository, CategoriaRepository categoriaRepository,
			OcasiaoRepository ocasiaoRepository, CaracteristicaAlimentarRepository caracteristicaRepository,
			UnidadeMedidaRepository unidadeRepository,
			@Value("${meu-cardapio.demonstracao.senha:}") String senhaConfigurada) {
		this.usuarioService = usuarioService;
		this.usuarioRepository = usuarioRepository;
		this.receitaService = receitaService;
		this.ingredienteService = ingredienteService;
		this.ingredienteRepository = ingredienteRepository;
		this.categoriaRepository = categoriaRepository;
		this.ocasiaoRepository = ocasiaoRepository;
		this.caracteristicaRepository = caracteristicaRepository;
		this.unidadeRepository = unidadeRepository;
		this.senhaConfigurada = senhaConfigurada;
	}

	@Override
	public void run(ApplicationArguments args) {
		if (senhaConfigurada.isBlank()) {
			return;
		}
		int publicadas = carregar(senhaConfigurada);
		if (publicadas > 0) {
			log.info("Dados de demonstração carregados: 4 usuários e {} receitas.", publicadas);
		}
	}

	/**
	 * Cria os usuários e as receitas de demonstração, se ainda não existirem.
	 *
	 * @param senha a senha dos quatro usuários
	 * @return quantas receitas foram publicadas (zero se nada foi feito)
	 */
	public int carregar(String senha) {
		if (senha.length() < CadastroFormulario.SENHA_MINIMO || senha.length() > CadastroFormulario.SENHA_MAXIMO) {
			log.error("Dados de demonstração NÃO carregados: a senha deve ter de {} a {} caracteres.",
					CadastroFormulario.SENHA_MINIMO, CadastroFormulario.SENHA_MAXIMO);
			return 0;
		}
		if (usuarioRepository.existsByEmail(EMAIL_MARIANA)) {
			return 0;
		}

		carregarCadastrosDeReferencia();
		receitasPublicadas = 0;

		receitasDaMariana(usuario("Mariana Alves", EMAIL_MARIANA, senha));
		receitasDoRafael(usuario("Rafael Costa", EMAIL_RAFAEL, senha));
		receitasDaJoana(usuario("Joana Pereira", EMAIL_JOANA, senha));
		receitasDoLucas(usuario("Lucas Martins", EMAIL_LUCAS, senha));

		return receitasPublicadas;
	}

	// ------------------------------------------------------------------ as receitas

	private void receitasDaMariana(Long autora) {
		publicar(autora, "Macarrão cremoso da família",
				"Uma receita prática, cheia de sabor e perfeita para reunir todo mundo à mesa.",
				"Massas", Dificuldade.FACIL, 30, 4, List.of("Almoço", "Jantar"), List.of("Vegetariana"),
				List.of(item("Macarrão", "500", "Grama"), item("Creme de leite", "200", "Grama"),
						item("Queijo parmesão", "50", "Grama", "ralado"), item("Alho", "2", "Unidade", "dentes picados"),
						item("Manteiga", "1", "Colher de sopa"), aGosto("Sal")),
				"""
				Cozinhe o macarrão em água fervente com sal até ficar al dente e escorra, guardando uma concha da água do cozimento.

				Na mesma panela, derreta a manteiga e doure o alho em fogo baixo.

				Junte o creme de leite e metade do queijo, mexendo até formar um molho liso. Se ficar grosso, acrescente um pouco da água do cozimento.

				Volte o macarrão para a panela, misture bem e sirva com o restante do queijo por cima.
				""");

		publicar(autora, "Salada colorida de verão", "Leve, crocante e pronta em poucos minutos.", "Saladas",
				Dificuldade.FACIL, 15, 2, List.of("Almoço"), List.of("Vegana", "Vegetariana"),
				List.of(item("Alface", "1", "Unidade", "pé pequeno"), item("Tomate", "2", "Unidade"),
						item("Pepino", "1", "Unidade"), item("Cenoura", "1", "Unidade", "ralada"),
						item("Azeite de oliva", "2", "Colher de sopa"), item("Limão", "1", "Unidade", "suco"),
						aGosto("Sal")),
				"""
				Lave bem as folhas e os legumes.

				Rasgue a alface com as mãos, corte o tomate em gomos e o pepino em rodelas finas.

				Misture tudo em uma tigela com a cenoura ralada.

				Tempere com o azeite, o suco de limão e o sal na hora de servir.
				""");

		publicar(autora, "Bolo de cenoura com cobertura de chocolate",
				"O bolo de liquidificador que nunca falha, com casquinha de chocolate.", "Bolos e tortas",
				Dificuldade.MEDIA, 60, 10, List.of("Café da manhã", "Lanche"), List.of("Vegetariana"),
				List.of(item("Cenoura", "3", "Unidade", "médias, em rodelas"), item("Ovo", "3", "Unidade"),
						item("Óleo", "1", "Xícara"), item("Açúcar refinado", "2", "Xícara"),
						item("Farinha de trigo", "2", "Xícara"), item("Fermento químico", "1", "Colher de sopa"),
						item("Chocolate em pó", "4", "Colher de sopa", "para a cobertura"),
						item("Leite integral", "0.5", "Xícara", "para a cobertura"),
						item("Manteiga", "1", "Colher de sopa", "para a cobertura")),
				"""
				Preaqueça o forno a 180 °C e unte uma forma com furo central.

				Bata no liquidificador a cenoura, os ovos e o óleo até ficar homogêneo.

				Em uma tigela, misture o açúcar e a farinha. Junte o creme do liquidificador e mexa. Por último, acrescente o fermento.

				Asse por cerca de 40 minutos, até o palito sair limpo.

				Para a cobertura, leve ao fogo o chocolate, o leite e a manteiga, mexendo até engrossar. Despeje sobre o bolo ainda morno.
				""");

		publicar(autora, "Café coado da manhã", "Simples e bem feito: o começo de qualquer dia.", "Cafés",
				Dificuldade.FACIL, 10, 4, List.of("Café da manhã"), List.of("Vegana", "Vegetariana"),
				List.of(item("Café em pó", "4", "Colher de sopa"), item("Água", "1", "Litro")),
				"""
				Aqueça a água até começar a formar bolhas pequenas, sem deixar ferver por completo.

				Coloque o pó no coador e molhe com um pouco de água quente, só para umedecer. Espere meio minuto.

				Despeje o restante da água aos poucos, em movimentos circulares.

				Sirva em seguida.
				""");

		publicar(autora, "Arroz soltinho", "O acompanhamento de todo dia, no ponto certo.", "Acompanhamentos",
				Dificuldade.FACIL, 25, 4, List.of("Almoço", "Jantar"), List.of("Vegana", "Vegetariana"),
				List.of(item("Arroz", "2", "Xícara"), item("Água", "4", "Xícara", "fervente"),
						item("Alho", "2", "Unidade", "dentes picados"), item("Óleo", "1", "Colher de sopa"),
						aGosto("Sal")),
				"""
				Lave o arroz e deixe escorrer.

				Aqueça o óleo, doure o alho e refogue o arroz por um minuto, mexendo.

				Junte a água fervente e o sal. Quando voltar a ferver, abaixe o fogo e tampe parcialmente.

				Cozinhe até a água secar. Desligue, tampe por completo e deixe descansar cinco minutos antes de soltar com um garfo.
				""");
	}

	private void receitasDoRafael(Long autor) {
		publicar(autor, "Pizza caseira de domingo",
				"Massa macia e molho simples. O segredo está em deixar a massa descansar.", "Pratos e refeições",
				Dificuldade.MEDIA, 90, 6, List.of("Jantar", "Festa"), List.of("Vegetariana"),
				List.of(item("Farinha de trigo", "500", "Grama"), item("Água", "300", "Mililitro", "morna"),
						item("Fermento biológico seco", "10", "Grama"), item("Azeite de oliva", "2", "Colher de sopa"),
						item("Sal", "1", "Colher de chá"), item("Molho de tomate", "200", "Grama"),
						item("Queijo muçarela", "300", "Grama", "ralado")),
				"""
				Dissolva o fermento na água morna. Junte a farinha, o azeite e o sal e sove por dez minutos, até a massa ficar lisa.

				Cubra com um pano e deixe descansar por uma hora, ou até dobrar de volume.

				Preaqueça o forno na temperatura máxima. Abra a massa em duas formas untadas.

				Espalhe o molho, cubra com o queijo e asse por 12 a 15 minutos, até as bordas dourarem.
				""");

		publicar(autor, "Frango grelhado com limão", "Rápido, suculento e bom para a marmita da semana.", "Aves",
				Dificuldade.FACIL, 30, 4, List.of("Almoço", "Jantar"), List.of(),
				List.of(item("Peito de frango", "600", "Grama", "em filés"), item("Limão", "2", "Unidade", "suco"),
						item("Alho", "3", "Unidade", "dentes amassados"),
						item("Azeite de oliva", "1", "Colher de sopa"), aGosto("Sal"), aGosto("Pimenta-do-reino")),
				"""
				Tempere os filés com o suco de limão, o alho, o sal e a pimenta. Deixe descansar por quinze minutos.

				Aqueça bem uma frigideira com o azeite.

				Grelhe os filés por quatro a cinco minutos de cada lado, sem mexer, até dourarem e cozinharem por dentro.

				Deixe descansar dois minutos antes de servir.
				""");

		publicar(autor, "Feijão caseiro", "Caldo grosso e tempero de casa.", "Pratos e refeições", Dificuldade.MEDIA,
				70, 6, List.of("Almoço"), List.of("Vegana", "Vegetariana"),
				List.of(item("Feijão", "500", "Grama", "deixado de molho"), item("Água", "1.5", "Litro"),
						item("Alho", "3", "Unidade", "dentes picados"), item("Cebola", "1", "Unidade", "picada"),
						item("Óleo", "1", "Colher de sopa"), aGosto("Sal")),
				"""
				Escorra o feijão que ficou de molho e leve à panela de pressão com a água.

				Depois que pegar pressão, cozinhe por cerca de 30 minutos. Espere a pressão sair antes de abrir.

				Em outra panela, aqueça o óleo e refogue a cebola e o alho até dourarem.

				Junte duas conchas de feijão ao refogado, amasse com a colher e devolva tudo à panela. Acerte o sal e ferva por mais dez minutos, para engrossar o caldo.
				""");

		publicar(autor, "Carne moída refogada", "Serve de recheio, de molho ou de mistura para o arroz.", "Carnes",
				Dificuldade.FACIL, 25, 4, List.of("Almoço", "Jantar"), List.of(),
				List.of(item("Carne moída", "500", "Grama"), item("Cebola", "1", "Unidade", "picada"),
						item("Tomate", "2", "Unidade", "picados"), item("Alho", "2", "Unidade", "dentes picados"),
						item("Óleo", "1", "Colher de sopa"), aGosto("Sal"), aGosto("Cheiro-verde")),
				"""
				Aqueça o óleo e refogue a cebola e o alho.

				Junte a carne e mexa, desmanchando os pedaços, até ela perder a cor rosada e a água secar.

				Acrescente o tomate e o sal. Cozinhe em fogo médio por dez minutos.

				Finalize com o cheiro-verde picado.
				""");

		publicar(autor, "Molho de tomate caseiro", "Faça em quantidade e congele em porções.", "Molhos",
				Dificuldade.FACIL, 40, 6, List.of("Almoço", "Jantar"), List.of("Vegana", "Vegetariana"),
				List.of(item("Tomate", "1", "Quilograma", "bem maduros"), item("Cebola", "1", "Unidade", "picada"),
						item("Alho", "3", "Unidade", "dentes picados"),
						item("Azeite de oliva", "2", "Colher de sopa"), aGosto("Sal")),
				"""
				Corte os tomates em pedaços, sem tirar a pele.

				Aqueça o azeite e refogue a cebola e o alho até ficarem macios.

				Junte os tomates e o sal. Cozinhe em fogo baixo, com a panela semitampada, por 30 minutos, mexendo de vez em quando.

				Bata no liquidificador se quiser um molho liso.
				""");
	}

	private void receitasDaJoana(Long autora) {
		publicar(autora, "Creme de frutas refrescante",
				"Leve, colorido e ótimo para servir gelado nos dias mais quentes.", "Sobremesas", Dificuldade.FACIL,
				20, 5, List.of("Lanche", "Festa"), List.of("Vegetariana"),
				List.of(item("Morango", "300", "Grama"), item("Banana", "2", "Unidade"),
						item("Iogurte natural", "400", "Grama"), item("Mel", "2", "Colher de sopa")),
				"""
				Lave os morangos e tire os cabinhos. Reserve alguns para decorar.

				Bata no liquidificador os morangos, as bananas, o iogurte e o mel até formar um creme.

				Distribua em taças e leve à geladeira por pelo menos uma hora.

				Decore com os morangos reservados na hora de servir.
				""");

		publicar(autora, "Brigadeiro de colher", "O doce de festa, sem precisar enrolar.", "Doces", Dificuldade.FACIL,
				20, 8, List.of("Festa"), List.of("Vegetariana"),
				List.of(item("Leite condensado", "395", "Grama"), item("Chocolate em pó", "3", "Colher de sopa"),
						item("Manteiga", "1", "Colher de sopa")),
				"""
				Coloque todos os ingredientes em uma panela de fundo grosso.

				Leve ao fogo baixo, mexendo sem parar com uma espátula.

				Quando o doce começar a desgrudar do fundo da panela, mas ainda estiver cremoso, desligue.

				Passe para um pote e deixe esfriar antes de servir.
				""");

		publicar(autora, "Vitamina de banana com aveia", "Um café da manhã que fica pronto em cinco minutos.",
				"Sucos e vitaminas", Dificuldade.FACIL, 5, 2, List.of("Café da manhã", "Lanche"),
				List.of("Vegetariana"),
				List.of(item("Banana", "2", "Unidade", "bem maduras"), item("Leite integral", "400", "Mililitro", "gelado"),
						item("Aveia", "2", "Colher de sopa"), item("Mel", "1", "Colher de sopa")),
				"""
				Coloque todos os ingredientes no liquidificador.

				Bata por um minuto, até ficar cremoso.

				Sirva em seguida.
				""");

		publicar(autora, "Suco de laranja natural", "Só fruta, espremida na hora.", "Bebidas", Dificuldade.FACIL, 10,
				2, List.of("Café da manhã"), List.of("Vegana", "Vegetariana"),
				List.of(item("Laranja", "6", "Unidade"), aGosto("Gelo")),
				"""
				Lave as laranjas e corte ao meio.

				Esprema e coe, se preferir sem bagaço.

				Sirva em seguida, com gelo.
				""");

		publicar(autora, "Maçã assada com canela", "Sobremesa quentinha, com poucos ingredientes.", "Sobremesas",
				Dificuldade.FACIL, 35, 4, List.of("Lanche"), List.of("Vegetariana"),
				List.of(item("Maçã", "4", "Unidade"), item("Canela em pó", "1", "Colher de chá"),
						item("Mel", "2", "Colher de sopa")),
				"""
				Preaqueça o forno a 180 °C.

				Lave as maçãs e retire o miolo com uma faca pequena, sem furar o fundo.

				Coloque as maçãs em um refratário, regue o centro de cada uma com o mel e polvilhe a canela.

				Asse por cerca de 25 minutos, até ficarem macias.
				""");
	}

	private void receitasDoLucas(Long autor) {
		publicar(autor, "Sopa de abóbora", "Cremosa sem levar creme: o segredo é a própria abóbora.", "Sopas e caldos",
				Dificuldade.FACIL, 40, 4, List.of("Jantar"), List.of("Vegana", "Vegetariana"),
				List.of(item("Abóbora", "800", "Grama", "sem casca, em cubos"), item("Cebola", "1", "Unidade", "picada"),
						item("Alho", "2", "Unidade", "dentes picados"), item("Água", "1", "Litro"),
						item("Azeite de oliva", "1", "Colher de sopa"), aGosto("Sal")),
				"""
				Aqueça o azeite e refogue a cebola e o alho.

				Junte a abóbora, mexa por dois minutos e cubra com a água.

				Cozinhe por cerca de 25 minutos, até a abóbora ficar bem macia.

				Bata no liquidificador com cuidado, por estar quente, acerte o sal e sirva.
				""");

		publicar(autor, "Purê de batata", "Macio e amanteigado, para acompanhar qualquer prato.", "Acompanhamentos",
				Dificuldade.FACIL, 30, 4, List.of("Almoço", "Jantar"), List.of("Vegetariana"),
				List.of(item("Batata", "1", "Quilograma"), item("Leite integral", "200", "Mililitro", "quente"),
						item("Manteiga", "2", "Colher de sopa"), aGosto("Sal")),
				"""
				Descasque as batatas, corte em pedaços e cozinhe em água com sal até ficarem bem macias.

				Escorra e amasse ainda quentes.

				Leve de volta ao fogo baixo, junte a manteiga e vá acrescentando o leite aos poucos, mexendo até ficar cremoso.

				Acerte o sal e sirva.
				""");

		publicar(autor, "Tilápia ao forno com batatas", "Um prato completo em uma só assadeira.",
				"Peixes e frutos do mar", Dificuldade.MEDIA, 45, 4, List.of("Almoço", "Jantar"), List.of(),
				List.of(item("Filé de tilápia", "600", "Grama"), item("Limão", "2", "Unidade", "suco"),
						item("Batata", "3", "Unidade", "em rodelas finas"), item("Cebola", "1", "Unidade", "em rodelas"),
						item("Azeite de oliva", "2", "Colher de sopa"), aGosto("Sal")),
				"""
				Tempere os filés com o suco de limão e o sal. Reserve por dez minutos.

				Preaqueça o forno a 200 °C.

				Forre uma assadeira com as batatas e a cebola, regue com metade do azeite e asse por quinze minutos.

				Coloque os filés por cima, regue com o restante do azeite e asse por mais quinze minutos, até o peixe soltar em lascas.
				""");

		publicar(autor, "Linguiça na brasa com vinagrete", "O clássico do fim de semana.", "Carnes", Dificuldade.FACIL,
				40, 6, List.of("Churrasco"), List.of(),
				List.of(item("Linguiça", "1", "Quilograma"), item("Tomate", "3", "Unidade", "em cubos pequenos"),
						item("Cebola", "1", "Unidade", "em cubos pequenos"),
						item("Azeite de oliva", "3", "Colher de sopa"), item("Limão", "1", "Unidade", "suco"),
						aGosto("Cheiro-verde"), aGosto("Sal")),
				"""
				Para o vinagrete, misture o tomate, a cebola e o cheiro-verde picado. Tempere com o azeite, o suco de limão e o sal. Leve à geladeira.

				Fure as linguiças com um garfo.

				Asse na grelha, em brasa média, virando de vez em quando, por cerca de 25 minutos.

				Sirva com o vinagrete gelado.
				""");
	}

	// ------------------------------------------------------------------ apoio

	/** Uma linha de ingrediente com quantidade e unidade. */
	private record Item(String ingrediente, String quantidade, String unidade, String observacao) {
	}

	private static Item item(String ingrediente, String quantidade, String unidade) {
		return new Item(ingrediente, quantidade, unidade, null);
	}

	private static Item item(String ingrediente, String quantidade, String unidade, String observacao) {
		return new Item(ingrediente, quantidade, unidade, observacao);
	}

	/** Ingrediente sem quantidade nem unidade. */
	private static Item aGosto(String ingrediente) {
		return new Item(ingrediente, null, null, null);
	}

	private Long usuario(String nome, String email, String senha) {
		CadastroFormulario formulario = new CadastroFormulario();
		formulario.setNome(nome);
		formulario.setEmail(email);
		formulario.setSenha(senha);
		formulario.setConfirmacaoSenha(senha);
		return usuarioService.cadastrar(formulario).getId();
	}

	private void publicar(Long autorId, String titulo, String descricao, String categoria, Dificuldade dificuldade,
			int minutos, int porcoes, List<String> nomesDasOcasioes, List<String> nomesDasCaracteristicas,
			List<Item> itens, String modoPreparo) {
		try {
			ReceitaFormulario formulario = new ReceitaFormulario();
			formulario.setTitulo(titulo);
			formulario.setDescricao(descricao);
			formulario.setModoPreparo(modoPreparo);
			formulario.setTempoPreparoMinutos(minutos);
			formulario.setDificuldade(dificuldade);
			formulario.setRendimentoPorcoes(porcoes);
			formulario.setCategoriaId(idDe(categorias, categoria, "categoria"));
			for (String ocasiao : nomesDasOcasioes) {
				formulario.getOcasiaoIds().add(idDe(ocasioes, ocasiao, "ocasião"));
			}
			for (String caracteristica : nomesDasCaracteristicas) {
				formulario.getCaracteristicaIds().add(idDe(caracteristicas, caracteristica, "característica"));
			}
			List<ItemReceitaFormulario> linhas = new ArrayList<>();
			for (Item item : itens) {
				ItemReceitaFormulario linha = new ItemReceitaFormulario();
				linha.setIngredienteId(idDoIngrediente(item.ingrediente()));
				if (item.quantidade() != null) {
					linha.setQuantidade(new BigDecimal(item.quantidade()));
					linha.setUnidadeMedidaId(idDe(unidades, item.unidade(), "unidade de medida"));
				}
				linha.setObservacao(item.observacao());
				linhas.add(linha);
			}
			formulario.setItens(linhas);

			receitaService.publicar(formulario, autorId);
			receitasPublicadas++;
		} catch (RegraDeNegocioException | IllegalStateException e) {
			// Uma receita com problema não impede as outras. Acontece, por exemplo,
			// se o administrador tiver inativado ou renomeado uma categoria.
			log.warn("Receita de demonstração \"{}\" não publicada: {}", titulo, e.getMessage());
		}
	}

	private void carregarCadastrosDeReferencia() {
		categorias = new HashMap<>();
		categoriaRepository.findAll().forEach(c -> categorias.put(chave(c.getNome()), c.getId()));
		ocasioes = new HashMap<>();
		ocasiaoRepository.findAll().forEach(o -> ocasioes.put(chave(o.getNome()), o.getId()));
		caracteristicas = new HashMap<>();
		caracteristicaRepository.findAll().forEach(c -> caracteristicas.put(chave(c.getNome()), c.getId()));
		unidades = new HashMap<>();
		unidadeRepository.findAll().forEach(u -> unidades.put(chave(u.getNome()), u.getId()));
		ingredientes = new HashMap<>();
		ingredienteRepository.findAll().forEach(i -> ingredientes.put(chave(i.getNome()), i.getId()));
	}

	private static Long idDe(Map<String, Long> cadastro, String nome, String tipo) {
		Long id = cadastro.get(chave(nome));
		if (id == null) {
			throw new IllegalStateException("não existe a " + tipo + " \"" + nome + "\"");
		}
		return id;
	}

	/** O ingrediente do catálogo; se ainda não existir, é cadastrado. */
	private Long idDoIngrediente(String nome) {
		return ingredientes.computeIfAbsent(chave(nome), chaveDoNome -> {
			IngredienteFormulario formulario = new IngredienteFormulario();
			formulario.setNome(nome);
			return ingredienteService.cadastrar(formulario).getId();
		});
	}

	private static String chave(String nome) {
		return nome.strip().toLowerCase(Locale.ROOT);
	}
}
