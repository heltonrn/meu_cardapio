package volvet.meu_cardapio.receita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.apoio.ImagensTeste;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentarRepository;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.categoria.CategoriaRepository;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.compartilhado.web.Paginacao;
import volvet.meu_cardapio.ingrediente.IngredienteRepository;
import volvet.meu_cardapio.ocasiao.Ocasiao;
import volvet.meu_cardapio.ocasiao.OcasiaoRepository;
import volvet.meu_cardapio.usuario.Perfil;
import volvet.meu_cardapio.usuario.Usuario;
import volvet.meu_cardapio.usuario.UsuarioRepository;

/**
 * Feed e Explorar contra o PostgreSQL de verdade (banco meu_cardapio_teste).
 *
 * A consulta com filtros é montada em Java (ReceitaEspecificacao), então só
 * dá para saber se ela está certa executando no banco. Cada teste combina os
 * filtros de um jeito e confere quais receitas voltam.
 *
 * Cenário, criado antes de cada teste (da mais antiga para a mais recente):
 * - "Bolo de fubá": Bolos e tortas, Lanche, Fácil, 50 min (autora);
 * - "Salada verde": Saladas, Almoço, Vegana e Vegetariana, Fácil, 10 min (autora);
 * - "Sopa de legumes": Sopas e caldos, Almoço e Jantar, Vegetariana, Média, 40 min (outra pessoa);
 * - "Receita oculta": Saladas, Almoço (outra pessoa), ocultada pela moderação.
 */
@SpringBootTest
@ActiveProfiles("teste")
@Transactional
class ReceitaConsultaIntegracaoTest {

	@Autowired
	private ReceitaConsultaService consultaService;

	@Autowired
	private ReceitaService receitaService;

	@Autowired
	private FotoReceitaService fotoService;

	@Autowired
	private UsuarioRepository usuarioRepository;

	@Autowired
	private CategoriaRepository categoriaRepository;

	@Autowired
	private OcasiaoRepository ocasiaoRepository;

	@Autowired
	private CaracteristicaAlimentarRepository caracteristicaRepository;

	@Autowired
	private IngredienteRepository ingredienteRepository;

	@Autowired
	private EntityManager entityManager;

	private Usuario autora;
	private Usuario outraPessoa;
	private Long idDoBolo;

	@BeforeEach
	void cenario() {
		autora = usuarioRepository.save(DadosTeste.usuarioNovo("autora@exemplo.com", Perfil.USUARIO));
		outraPessoa = usuarioRepository.save(DadosTeste.usuarioNovo("outra@exemplo.com", Perfil.USUARIO));

		idDoBolo = publicar(autora, "Bolo de fubá", null, "Bolos e tortas", Dificuldade.FACIL, 50, List.of("Lanche"),
				List.of());
		publicar(autora, "Salada verde", "Folhas frescas com limão.", "Saladas", Dificuldade.FACIL, 10,
				List.of("Almoço"), List.of("Vegana", "Vegetariana"));
		publicar(outraPessoa, "Sopa de legumes", null, "Sopas e caldos", Dificuldade.MEDIA, 40,
				List.of("Jantar", "Almoço"), List.of("Vegetariana"));
		Long idDaOculta = publicar(outraPessoa, "Receita oculta", null, "Saladas", Dificuldade.FACIL, 10,
				List.of("Almoço"), List.of());
		receitaService.alterarSituacao(idDaOculta, SituacaoReceita.OCULTA);

		gravarEEsquecer();
	}

	// ------------------------------------------------------------------ apoio

	private Long publicar(Usuario autor, String titulo, String descricao, String categoria, Dificuldade dificuldade,
			int minutos, List<String> ocasioes, List<String> caracteristicas) {
		ReceitaFormulario formulario = new ReceitaFormulario();
		formulario.setTitulo(titulo);
		formulario.setDescricao(descricao);
		formulario.setModoPreparo("Misture e sirva.");
		formulario.setTempoPreparoMinutos(minutos);
		formulario.setDificuldade(dificuldade);
		formulario.setRendimentoPorcoes(4);
		formulario.setCategoriaId(categoria(categoria));
		ocasioes.forEach(nome -> formulario.getOcasiaoIds().add(ocasiao(nome)));
		caracteristicas.forEach(nome -> formulario.getCaracteristicaIds().add(caracteristica(nome)));
		ItemReceitaFormulario sal = new ItemReceitaFormulario();
		sal.setIngredienteId(ingredienteRepository.findAll().stream().filter(i -> i.getNome().equals("Sal"))
				.findFirst().orElseThrow().getId());
		formulario.getItens().add(sal);
		return receitaService.publicar(formulario, autor.getId()).getId();
	}

	private Long categoria(String nome) {
		return categoriaRepository.findAll().stream().filter(c -> c.getNome().equals(nome)).findFirst().orElseThrow()
				.getId();
	}

	private Long ocasiao(String nome) {
		return ocasiaoRepository.findAll().stream().filter(o -> o.getNome().equals(nome)).findFirst().orElseThrow()
				.getId();
	}

	private Long caracteristica(String nome) {
		return caracteristicaRepository.findAll().stream().filter(c -> c.getNome().equals(nome)).findFirst()
				.orElseThrow().getId();
	}

	private void gravarEEsquecer() {
		entityManager.flush();
		entityManager.clear();
	}

	/** Os títulos que a busca devolve, na ordem. */
	private List<String> titulos(FiltroReceitas filtro) {
		return consultaService.buscar(filtro, 0, autora.getId()).getContent().stream().map(CartaoReceita::getTitulo)
				.toList();
	}

	private CartaoReceita cartao(String titulo) {
		return consultaService.buscar(new FiltroReceitas(), 0, autora.getId()).getContent().stream()
				.filter(c -> c.getTitulo().equals(titulo)).findFirst().orElseThrow();
	}

	// ------------------------------------------------------------------ feed

	@Test
	void feedTrazAsPublicadasDaMaisRecenteParaAMaisAntigaESemAOculta() {
		assertThat(titulos(new FiltroReceitas())).containsExactly("Sopa de legumes", "Salada verde", "Bolo de fubá");
	}

	@Test
	void cartaoVemComCategoriaAutorEEtiquetasNaOrdemCerta() {
		CartaoReceita salada = cartao("Salada verde");
		CartaoReceita sopa = cartao("Sopa de legumes");

		assertThat(salada.getCategoria()).endsWith("Saladas");
		assertThat(salada.getAutorNome()).isEqualTo(autora.getNome());
		assertThat(salada.getAutorId()).isEqualTo(autora.getId());
		assertThat(salada.getDescricao()).isEqualTo("Folhas frescas com limão.");
		// Características em ordem alfabética, depois as ocasiões na ordem do dia.
		assertThat(salada.getEtiquetas()).containsExactly("Vegana", "Vegetariana", "Almoço");
		assertThat(sopa.getEtiquetas()).containsExactly("Vegetariana", "Almoço", "Jantar");
		assertThat(cartao("Bolo de fubá").getEtiquetas()).containsExactly("Lanche");
	}

	@Test
	void cartaoMarcaAsReceitasDeQuemEstaVendo() {
		assertThat(cartao("Salada verde").isDoAutor()).isTrue();
		assertThat(cartao("Sopa de legumes").isDoAutor()).isFalse();
	}

	@Test
	void cartaoTrazAVersaoDaFotoSoParaQuemTemFoto() {
		fotoService.salvar(idDoBolo, autora.getId(), ImagensTeste.png(400, 300));
		gravarEEsquecer();

		assertThat(cartao("Bolo de fubá").getFotoVersao()).isNotNull();
		assertThat(cartao("Salada verde").getFotoVersao()).isNull();
	}

	@Test
	void receitasDeContaDesativadaSomemDoFeedEOAutorDeixaDeTerPagina() {
		Usuario desativada = usuarioRepository.findById(outraPessoa.getId()).orElseThrow();
		desativada.setAtivo(false);
		gravarEEsquecer();

		assertThat(titulos(new FiltroReceitas())).containsExactly("Salada verde", "Bolo de fubá");
		assertThatThrownBy(() -> consultaService.perfilDoAutor(outraPessoa.getId()))
				.isInstanceOf(RegistroNaoEncontradoException.class);
	}

	// ------------------------------------------------------------------ filtros

	@Test
	void textoProcuraNoTituloENaDescricaoSemDiferenciarMaiusculas() {
		FiltroReceitas noTitulo = new FiltroReceitas();
		noTitulo.setTexto("  SALADA ");
		FiltroReceitas naDescricao = new FiltroReceitas();
		naDescricao.setTexto("folhas");

		assertThat(titulos(noTitulo)).containsExactly("Salada verde");
		assertThat(titulos(naDescricao)).containsExactly("Salada verde");
	}

	/** "%" e "_" digitados pelo usuário são texto comum, e não curingas do LIKE. */
	@Test
	void curingasDigitadosNaoViramCuringasDaConsulta() {
		FiltroReceitas porcento = new FiltroReceitas();
		porcento.setTexto("%");
		FiltroReceitas sublinhado = new FiltroReceitas();
		sublinhado.setTexto("s_pa");

		assertThat(titulos(porcento)).isEmpty();
		assertThat(titulos(sublinhado)).isEmpty();
	}

	@Test
	void filtraPorCategoria() {
		FiltroReceitas filtro = new FiltroReceitas();
		filtro.setCategoriaId(categoria("Saladas"));

		// A "Receita oculta" também é da categoria Saladas, mas não aparece.
		assertThat(titulos(filtro)).containsExactly("Salada verde");
	}

	@Test
	void filtraPorOcasiao() {
		FiltroReceitas filtro = new FiltroReceitas();
		filtro.setOcasiaoId(ocasiao("Almoço"));

		assertThat(titulos(filtro)).containsExactly("Sopa de legumes", "Salada verde");
	}

	@Test
	void comVariasCaracteristicasAReceitaPrecisaTerTodas() {
		FiltroReceitas uma = new FiltroReceitas();
		uma.getCaracteristicaIds().add(caracteristica("Vegetariana"));
		FiltroReceitas duas = new FiltroReceitas();
		duas.getCaracteristicaIds().add(caracteristica("Vegetariana"));
		duas.getCaracteristicaIds().add(caracteristica("Vegana"));

		assertThat(titulos(uma)).containsExactly("Sopa de legumes", "Salada verde");
		assertThat(titulos(duas)).containsExactly("Salada verde");
	}

	@Test
	void filtraPorDificuldadeEPorTempoMaximo() {
		FiltroReceitas media = new FiltroReceitas();
		media.setDificuldade(Dificuldade.MEDIA);
		FiltroReceitas rapidas = new FiltroReceitas();
		rapidas.setTempoMaximo(15);
		FiltroReceitas ateQuarenta = new FiltroReceitas();
		ateQuarenta.setTempoMaximo(40);

		assertThat(titulos(media)).containsExactly("Sopa de legumes");
		assertThat(titulos(rapidas)).containsExactly("Salada verde");
		assertThat(titulos(ateQuarenta)).containsExactly("Sopa de legumes", "Salada verde");
	}

	@Test
	void filtrosJuntosValemComoE() {
		FiltroReceitas almocoVegetarianoFacil = new FiltroReceitas();
		almocoVegetarianoFacil.setOcasiaoId(ocasiao("Almoço"));
		almocoVegetarianoFacil.getCaracteristicaIds().add(caracteristica("Vegetariana"));
		almocoVegetarianoFacil.setDificuldade(Dificuldade.FACIL);
		FiltroReceitas saladaNoJantar = new FiltroReceitas();
		saladaNoJantar.setCategoriaId(categoria("Saladas"));
		saladaNoJantar.setOcasiaoId(ocasiao("Jantar"));

		assertThat(titulos(almocoVegetarianoFacil)).containsExactly("Salada verde");
		assertThat(titulos(saladaNoJantar)).isEmpty();
	}

	@Test
	void filtraPorAutorEMontaOPerfilSemDadosDaConta() {
		FiltroReceitas filtro = new FiltroReceitas();
		filtro.setAutorId(autora.getId());

		assertThat(titulos(filtro)).containsExactly("Salada verde", "Bolo de fubá");
		PerfilAutor perfil = consultaService.perfilDoAutor(autora.getId());
		assertThat(perfil.getNome()).isEqualTo(autora.getNome());
		assertThat(perfil.getIniciais()).isEqualTo("MA");
	}

	// ------------------------------------------------------------------ paginação e opções

	@Test
	void feedEPaginadoEAContagemConsideraOsFiltros() {
		for (int numero = 1; numero <= 9; numero++) {
			publicar(autora, "Receita extra " + numero, null, "Doces", Dificuldade.FACIL, 20, List.of("Festa"),
					List.of());
		}
		gravarEEsquecer();
		FiltroReceitas doces = new FiltroReceitas();
		doces.setCategoriaId(categoria("Doces"));

		Page<CartaoReceita> primeira = consultaService.buscar(new FiltroReceitas(), 0, autora.getId());
		Page<CartaoReceita> alemDoFim = consultaService.buscar(new FiltroReceitas(), 99, autora.getId());

		assertThat(primeira.getTotalElements()).isEqualTo(12);
		assertThat(primeira.getContent()).hasSize(Paginacao.TAMANHO_PAGINA);
		assertThat(primeira.getContent().get(0).getTitulo()).isEqualTo("Receita extra 9");
		assertThat(alemDoFim.getNumber()).isEqualTo(1);
		assertThat(alemDoFim.getContent()).hasSize(2);
		assertThat(consultaService.buscar(doces, 0, autora.getId()).getTotalElements()).isEqualTo(9);
	}

	@Test
	void opcoesDeFiltroTrazemSoAtivosNaOrdemDeExibicao() {
		OpcoesFiltro opcoes = consultaService.opcoesDeFiltro();

		assertThat(opcoes.getCategorias()).extracting(Categoria::getNome).startsWith("Acompanhamentos", "Aves");
		assertThat(opcoes.getOcasioes()).extracting(Ocasiao::getNome).startsWith("Café da manhã", "Almoço", "Lanche");
		assertThat(opcoes.getCaracteristicas()).isNotEmpty();
	}
}
