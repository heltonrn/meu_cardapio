package volvet.meu_cardapio.receita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.AdditionalAnswers.returnsFirstArg;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyIterable;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;
import org.springframework.security.access.AccessDeniedException;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentar;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentarRepository;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.categoria.CategoriaRepository;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;
import volvet.meu_cardapio.ingrediente.Ingrediente;
import volvet.meu_cardapio.ingrediente.IngredienteRepository;
import volvet.meu_cardapio.ocasiao.Ocasiao;
import volvet.meu_cardapio.ocasiao.OcasiaoRepository;
import volvet.meu_cardapio.unidade.UnidadeMedida;
import volvet.meu_cardapio.unidade.UnidadeMedidaRepository;
import volvet.meu_cardapio.usuario.Perfil;
import volvet.meu_cardapio.usuario.Usuario;
import volvet.meu_cardapio.usuario.UsuarioRepository;

/**
 * Regras de negócio das receitas. Teste de unidade: todos os repositórios são
 * simulados, o mapeador (MapStruct) é o de verdade e o relógio é parado.
 *
 * Cenário fixo, montado no preparar():
 * - usuários: 1 (autora), 2 (outra pessoa);
 * - categoria 10 "Massas"; ocasiões 20 "Almoço" e 21 "Jantar";
 * - característica 30 "Vegetariana";
 * - ingredientes 40 "Farinha de trigo", 41 "Sal" e 42 "Banha" (INATIVO);
 * - unidade 50 "Xícara" (xíc.).
 */
class ReceitaServiceTest {

	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"),
			ZoneId.of("America/Sao_Paulo"));
	private static final LocalDateTime AGORA = LocalDateTime.of(2026, 12, 22, 12, 0);

	private static final long AUTORA = 1L;
	private static final long OUTRA_PESSOA = 2L;

	private ReceitaRepository receitaRepository;
	private IngredienteRepository ingredienteRepository;
	private CategoriaRepository categoriaRepository;
	private ReceitaService service;

	private Categoria massas;
	private Ocasiao almoco;
	private Ocasiao jantar;
	private CaracteristicaAlimentar vegetariana;
	private Ingrediente farinha;
	private Ingrediente sal;
	private Ingrediente banhaInativa;
	private UnidadeMedida xicara;

	@BeforeEach
	void preparar() {
		receitaRepository = mock(ReceitaRepository.class);
		ingredienteRepository = mock(IngredienteRepository.class);
		categoriaRepository = mock(CategoriaRepository.class);
		UsuarioRepository usuarioRepository = mock(UsuarioRepository.class);
		CaracteristicaAlimentarRepository caracteristicaRepository = mock(CaracteristicaAlimentarRepository.class);
		OcasiaoRepository ocasiaoRepository = mock(OcasiaoRepository.class);
		UnidadeMedidaRepository unidadeRepository = mock(UnidadeMedidaRepository.class);

		service = new ReceitaService(receitaRepository, Mappers.getMapper(ReceitaMapper.class), usuarioRepository,
				categoriaRepository, caracteristicaRepository, ocasiaoRepository, ingredienteRepository,
				unidadeRepository, RELOGIO);

		massas = new Categoria();
		massas.setId(10L);
		massas.setNome("Massas");
		massas.setIcone("🍝");
		massas.setAtivo(true);

		almoco = ocasiao(20L, "Almoço", 20);
		jantar = ocasiao(21L, "Jantar", 40);

		vegetariana = new CaracteristicaAlimentar();
		vegetariana.setId(30L);
		vegetariana.setNome("Vegetariana");
		vegetariana.setAtivo(true);

		farinha = ingrediente(40L, "Farinha de trigo", true);
		sal = ingrediente(41L, "Sal", true);
		banhaInativa = ingrediente(42L, "Banha", false);

		xicara = new UnidadeMedida();
		xicara.setId(50L);
		xicara.setNome("Xícara");
		xicara.setAbreviacao("xíc.");
		xicara.setAtivo(true);

		Usuario autora = DadosTeste.usuario(AUTORA, Perfil.USUARIO);
		when(usuarioRepository.findById(AUTORA)).thenReturn(Optional.of(autora));
		when(categoriaRepository.findById(10L)).thenReturn(Optional.of(massas));
		when(ocasiaoRepository.findAllById(anyIterable())).thenAnswer(chamada -> {
			List<Ocasiao> encontradas = new ArrayList<>();
			for (Object id : (Iterable<?>) chamada.getArgument(0)) {
				if (id.equals(20L)) {
					encontradas.add(almoco);
				} else if (id.equals(21L)) {
					encontradas.add(jantar);
				}
			}
			return encontradas;
		});
		when(caracteristicaRepository.findAllById(anyIterable())).thenAnswer(chamada -> {
			List<CaracteristicaAlimentar> encontradas = new ArrayList<>();
			for (Object id : (Iterable<?>) chamada.getArgument(0)) {
				if (id.equals(30L)) {
					encontradas.add(vegetariana);
				}
			}
			return encontradas;
		});
		when(ingredienteRepository.findById(40L)).thenReturn(Optional.of(farinha));
		when(ingredienteRepository.findById(41L)).thenReturn(Optional.of(sal));
		when(ingredienteRepository.findById(42L)).thenReturn(Optional.of(banhaInativa));
		when(unidadeRepository.findById(50L)).thenReturn(Optional.of(xicara));
		when(receitaRepository.save(any(Receita.class))).then(returnsFirstArg());
	}

	// ------------------------------------------------------------------ montagem dos dados

	private static Ocasiao ocasiao(long id, String nome, int ordem) {
		Ocasiao ocasiao = new Ocasiao();
		ocasiao.setId(id);
		ocasiao.setNome(nome);
		ocasiao.setOrdem(ordem);
		ocasiao.setAtivo(true);
		return ocasiao;
	}

	private static Ingrediente ingrediente(long id, String nome, boolean ativo) {
		Ingrediente ingrediente = new Ingrediente();
		ingrediente.setId(id);
		ingrediente.setNome(nome);
		ingrediente.setAtivo(ativo);
		return ingrediente;
	}

	private static ItemReceitaFormulario linha(Long ingredienteId, String quantidade, Long unidadeId,
			String observacao) {
		ItemReceitaFormulario linha = new ItemReceitaFormulario();
		linha.setIngredienteId(ingredienteId);
		linha.setQuantidade(quantidade == null ? null : new BigDecimal(quantidade));
		linha.setUnidadeMedidaId(unidadeId);
		linha.setObservacao(observacao);
		return linha;
	}

	/** Formulário válido: Massas, Almoço, 2 xíc. de farinha e sal a gosto. */
	private static ReceitaFormulario formularioValido() {
		ReceitaFormulario formulario = new ReceitaFormulario();
		formulario.setTitulo("  Macarrão   cremoso ");
		formulario.setDescricao("   ");
		formulario.setModoPreparo("  Cozinhe o macarrão.\n\nSirva quente.  ");
		formulario.setTempoPreparoMinutos(30);
		formulario.setDificuldade(Dificuldade.FACIL);
		formulario.setRendimentoPorcoes(4);
		formulario.setCategoriaId(10L);
		formulario.getOcasiaoIds().add(20L);
		formulario.getItens().add(linha(40L, "2.000", 50L, " peneirada "));
		formulario.getItens().add(new ItemReceitaFormulario());
		formulario.getItens().add(linha(41L, null, null, null));
		return formulario;
	}

	/** Uma receita da AUTORA como se já estivesse gravada (id 7), com farinha. */
	private Receita receitaGravada(SituacaoReceita situacao) {
		Receita receita = new Receita();
		receita.setId(7L);
		receita.setTitulo("Macarrão cremoso");
		receita.setModoPreparo("Cozinhe.");
		receita.setTempoPreparoMinutos(30);
		receita.setDificuldade(Dificuldade.FACIL);
		receita.setRendimentoPorcoes(4);
		receita.setSituacao(situacao);
		receita.setAutor(DadosTeste.usuario(AUTORA, Perfil.USUARIO));
		receita.setCategoria(massas);
		receita.getOcasioes().add(jantar);
		receita.getOcasioes().add(almoco);
		receita.getCaracteristicas().add(vegetariana);
		receita.setPublicadaEm(AGORA.minusDays(3));
		receita.setCriadoEm(AGORA.minusDays(3));
		receita.setAtualizadoEm(AGORA.minusDays(3));

		ReceitaIngrediente item = new ReceitaIngrediente();
		item.setReceita(receita);
		item.setIngrediente(farinha);
		item.setQuantidade(new BigDecimal("2.000"));
		item.setUnidadeMedida(xicara);
		item.setOrdem(0);
		receita.getIngredientes().add(item);

		when(receitaRepository.buscarCompleta(7L)).thenReturn(Optional.of(receita));
		return receita;
	}

	// ------------------------------------------------------------------ publicar

	@Test
	void publicarGravaComAutorSituacaoEDatasDefinidosPeloSistema() {
		Receita receita = service.publicar(formularioValido(), AUTORA);

		assertThat(receita.getAutor().getId()).isEqualTo(AUTORA);
		assertThat(receita.getSituacao()).isEqualTo(SituacaoReceita.PUBLICADA);
		assertThat(receita.getPublicadaEm()).isEqualTo(AGORA);
		assertThat(receita.getCategoria()).isSameAs(massas);
		assertThat(receita.getOcasioes()).containsExactly(almoco);
		verify(receitaRepository).save(receita);
	}

	@Test
	void publicarLimpaOsTextos() {
		Receita receita = service.publicar(formularioValido(), AUTORA);

		assertThat(receita.getTitulo()).isEqualTo("Macarrão cremoso");
		assertThat(receita.getDescricao()).isNull();
		// As quebras de linha do modo de preparo são mantidas.
		assertThat(receita.getModoPreparo()).isEqualTo("Cozinhe o macarrão.\n\nSirva quente.");
	}

	@Test
	void publicarIgnoraLinhasEmBrancoEMantemAOrdemDosIngredientes() {
		Receita receita = service.publicar(formularioValido(), AUTORA);

		assertThat(receita.getIngredientes()).hasSize(2);
		ReceitaIngrediente primeiro = receita.getIngredientes().get(0);
		ReceitaIngrediente segundo = receita.getIngredientes().get(1);
		assertThat(primeiro.getIngrediente()).isSameAs(farinha);
		assertThat(primeiro.getOrdem()).isZero();
		assertThat(primeiro.getObservacao()).isEqualTo("peneirada");
		assertThat(primeiro.getReceita()).isSameAs(receita);
		assertThat(segundo.getIngrediente()).isSameAs(sal);
		assertThat(segundo.getOrdem()).isEqualTo(1);
	}

	@Test
	void itemEscritoComoApareceNaReceita() {
		Receita receita = service.publicar(formularioValido(), AUTORA);

		assertThat(receita.getIngredientes()).extracting(ReceitaIngrediente::descrever)
				.containsExactly("2 xíc. de Farinha de trigo (peneirada)", "Sal a gosto");
	}

	@Test
	void receitaSemIngredienteERecusada() {
		ReceitaFormulario formulario = formularioValido();
		formulario.getItens().clear();
		formulario.getItens().add(new ItemReceitaFormulario());

		assertThatThrownBy(() -> service.publicar(formulario, AUTORA)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("pelo menos um ingrediente");
		verify(receitaRepository, never()).save(any());
	}

	@Test
	void receitaSemOcasiaoERecusada() {
		ReceitaFormulario formulario = formularioValido();
		formulario.getOcasiaoIds().clear();

		assertThatThrownBy(() -> service.publicar(formulario, AUTORA)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("pelo menos uma ocasião");
	}

	@Test
	void ingredienteInativoNaoEntraEmReceitaNova() {
		ReceitaFormulario formulario = formularioValido();
		formulario.getItens().add(linha(42L, null, null, null));

		assertThatThrownBy(() -> service.publicar(formulario, AUTORA)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("Banha");
		verify(receitaRepository, never()).save(any());
	}

	@Test
	void ingredienteRepetidoERecusado() {
		ReceitaFormulario formulario = formularioValido();
		formulario.getItens().add(linha(40L, "1", 50L, "para polvilhar"));

		assertThatThrownBy(() -> service.publicar(formulario, AUTORA)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("mais de uma vez");
	}

	@Test
	void quantidadeSemUnidadeERecusada() {
		ReceitaFormulario formulario = formularioValido();
		formulario.getItens().set(0, linha(40L, "2", null, null));

		assertThatThrownBy(() -> service.publicar(formulario, AUTORA)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("quantidade e a unidade juntas");
	}

	@Test
	void unidadeSemQuantidadeERecusada() {
		ReceitaFormulario formulario = formularioValido();
		formulario.getItens().set(0, linha(40L, null, 50L, null));

		assertThatThrownBy(() -> service.publicar(formulario, AUTORA)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("quantidade e a unidade juntas");
	}

	@Test
	void linhaPreenchidaSemIngredienteERecusada() {
		ReceitaFormulario formulario = formularioValido();
		formulario.getItens().add(linha(null, "1", 50L, null));

		assertThatThrownBy(() -> service.publicar(formulario, AUTORA)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("Escolha o ingrediente");
	}

	@Test
	void categoriaInativaNaoEntraEmReceitaNova() {
		massas.setAtivo(false);

		assertThatThrownBy(() -> service.publicar(formularioValido(), AUTORA))
				.isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("Massas");
	}

	// ------------------------------------------------------------------ editar e excluir

	@Test
	void autoraEditaETrocaAListaDeIngredientes() {
		Receita receita = receitaGravada(SituacaoReceita.PUBLICADA);

		service.editar(7L, formularioValido(), AUTORA);

		assertThat(receita.getTitulo()).isEqualTo("Macarrão cremoso");
		assertThat(receita.getAtualizadoEm()).isEqualTo(AGORA);
		assertThat(receita.getPublicadaEm()).isEqualTo(AGORA.minusDays(3));
		assertThat(receita.getIngredientes()).extracting(item -> item.getIngrediente().getNome())
				.containsExactly("Farinha de trigo", "Sal");
		// Os itens antigos são apagados no banco antes de os novos entrarem.
		verify(receitaRepository).flush();
	}

	@Test
	void edicaoMantemIngredienteQueFoiInativadoDepois() {
		Receita receita = receitaGravada(SituacaoReceita.PUBLICADA);
		farinha.setAtivo(false);

		service.editar(7L, formularioValido(), AUTORA);

		assertThat(receita.getIngredientes()).extracting(ReceitaIngrediente::getIngrediente).contains(farinha);
	}

	@Test
	void edicaoNaoAceitaIngredienteInativoQueAReceitaNaoTinha() {
		receitaGravada(SituacaoReceita.PUBLICADA);
		ReceitaFormulario formulario = formularioValido();
		formulario.getItens().add(linha(42L, null, null, null));

		assertThatThrownBy(() -> service.editar(7L, formulario, AUTORA)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("Banha");
	}

	@Test
	void edicaoNaoMudaASituacaoNemOAutor() {
		Receita receita = receitaGravada(SituacaoReceita.OCULTA);

		service.editar(7L, formularioValido(), AUTORA);

		assertThat(receita.getSituacao()).isEqualTo(SituacaoReceita.OCULTA);
		assertThat(receita.getAutor().getId()).isEqualTo(AUTORA);
	}

	@Test
	void outraPessoaNaoEditaNemExcluiNemAbreOFormulario() {
		receitaGravada(SituacaoReceita.PUBLICADA);

		assertThatThrownBy(() -> service.editar(7L, formularioValido(), OUTRA_PESSOA))
				.isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(() -> service.excluir(7L, OUTRA_PESSOA)).isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(() -> service.formularioDe(7L, OUTRA_PESSOA)).isInstanceOf(AccessDeniedException.class);

		verify(receitaRepository, never()).save(any());
		verify(receitaRepository, never()).delete(any(Receita.class));
	}

	@Test
	void autoraExcluiAPropriaReceita() {
		Receita receita = receitaGravada(SituacaoReceita.PUBLICADA);

		service.excluir(7L, AUTORA);

		verify(receitaRepository).delete(receita);
	}

	@Test
	void formularioDeEdicaoVemPreenchidoComIds() {
		receitaGravada(SituacaoReceita.PUBLICADA);

		ReceitaFormulario formulario = service.formularioDe(7L, AUTORA);

		assertThat(formulario.getTitulo()).isEqualTo("Macarrão cremoso");
		assertThat(formulario.getCategoriaId()).isEqualTo(10L);
		assertThat(formulario.getOcasiaoIds()).containsExactlyInAnyOrder(20L, 21L);
		assertThat(formulario.getCaracteristicaIds()).containsExactly(30L);
		assertThat(formulario.getItens()).hasSize(1);
		assertThat(formulario.getItens().get(0).getIngredienteId()).isEqualTo(40L);
		assertThat(formulario.getItens().get(0).getUnidadeMedidaId()).isEqualTo(50L);
		assertThat(formulario.getItens().get(0).getQuantidade()).isEqualByComparingTo("2");
	}

	// ------------------------------------------------------------------ ver e moderar

	@Test
	void detalheVemProntoParaATela() {
		receitaGravada(SituacaoReceita.PUBLICADA);

		ReceitaDetalhe detalhe = service.detalhar(7L, OUTRA_PESSOA, false);

		assertThat(detalhe.getCategoria()).isEqualTo("🍝 Massas");
		assertThat(detalhe.getDificuldade()).isEqualTo("Fácil");
		// Ocasiões na ordem de exibição (Almoço antes de Jantar), não na ordem em que foram gravadas.
		assertThat(detalhe.getOcasioes()).containsExactly("Almoço", "Jantar");
		assertThat(detalhe.getCaracteristicas()).containsExactly("Vegetariana");
		assertThat(detalhe.getIngredientes()).containsExactly("2 xíc. de Farinha de trigo");
		assertThat(detalhe.isDoAutor()).isFalse();
		assertThat(detalhe.isParaModerador()).isFalse();
	}

	@Test
	void receitaOcultaNaoExisteParaOutrosUsuarios() {
		receitaGravada(SituacaoReceita.OCULTA);

		assertThatThrownBy(() -> service.detalhar(7L, OUTRA_PESSOA, false))
				.isInstanceOf(RegistroNaoEncontradoException.class);
	}

	@Test
	void receitaOcultaContinuaVisivelParaAAutoraEParaOAdministrador() {
		receitaGravada(SituacaoReceita.OCULTA);

		assertThat(service.detalhar(7L, AUTORA, false).isDoAutor()).isTrue();
		assertThat(service.detalhar(7L, OUTRA_PESSOA, true).isParaModerador()).isTrue();
	}

	@Test
	void moderacaoOcultaEReexibeSemApagar() {
		Receita receita = receitaGravada(SituacaoReceita.PUBLICADA);

		service.alterarSituacao(7L, SituacaoReceita.OCULTA);
		assertThat(receita.isOculta()).isTrue();

		service.alterarSituacao(7L, SituacaoReceita.PUBLICADA);
		assertThat(receita.isOculta()).isFalse();
		verify(receitaRepository, never()).delete(any(Receita.class));
	}

	@Test
	void receitaInexistenteRespondeRegistroNaoEncontrado() {
		when(receitaRepository.buscarCompleta(99L)).thenReturn(Optional.empty());

		assertThatThrownBy(() -> service.detalhar(99L, AUTORA, false))
				.isInstanceOf(RegistroNaoEncontradoException.class);
		assertThatThrownBy(() -> service.excluir(99L, AUTORA)).isInstanceOf(RegistroNaoEncontradoException.class);
	}
}
