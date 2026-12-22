package volvet.meu_cardapio.feed;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.apoio.TesteWeb;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentar;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.ocasiao.Ocasiao;
import volvet.meu_cardapio.receita.CartaoReceita;
import volvet.meu_cardapio.receita.Dificuldade;
import volvet.meu_cardapio.receita.FiltroReceitas;
import volvet.meu_cardapio.receita.OpcoesFiltro;
import volvet.meu_cardapio.receita.PerfilAutor;
import volvet.meu_cardapio.receita.ReceitaConsultaService;

/**
 * Feed, Explorar e página do autor. O ReceitaConsultaService é simulado (a
 * consulta de verdade é conferida em ReceitaConsultaIntegracaoTest); aqui se
 * testa o que os controllers repassam e o que as telas mostram.
 *
 * Nos testes, o usuário comum logado tem id 1 (ver DadosTeste).
 */
@WebMvcTest(controllers = { FeedController.class, ExplorarController.class, AutorController.class })
@TesteWeb
class ComunidadeWebTest {

	private static final long USUARIO = 1L;

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private ReceitaConsultaService consultaService;

	@BeforeEach
	void opcoesELista() {
		Categoria massas = new Categoria();
		massas.setId(10L);
		massas.setNome("Massas");
		massas.setIcone("🍝");
		Ocasiao almoco = new Ocasiao();
		almoco.setId(20L);
		almoco.setNome("Almoço");
		CaracteristicaAlimentar vegetariana = new CaracteristicaAlimentar();
		vegetariana.setId(30L);
		vegetariana.setNome("Vegetariana");

		when(consultaService.opcoesDeFiltro())
				.thenReturn(new OpcoesFiltro(List.of(massas), List.of(almoco), List.of(vegetariana)));
		when(consultaService.buscar(any(), anyInt(), any())).thenReturn(Page.empty());
	}

	private static CartaoReceita cartao(String titulo, boolean doAutor, Long fotoVersao) {
		return CartaoReceita.builder().id(7L).titulo(titulo).descricao("Prática e saborosa.").categoria("🍝 Massas")
				.autorId(3L).autorNome("Mariana Alves").autorIniciais("MA").publicadaHa("há 18 minutos")
				.tempoPreparoMinutos(30).dificuldade("Fácil").rendimentoPorcoes(4)
				.etiquetas(List.of("Vegetariana", "Almoço")).fotoVersao(fotoVersao).doAutor(doAutor).build();
	}

	private void listaCom(CartaoReceita... cartoes) {
		when(consultaService.buscar(any(), anyInt(), any())).thenReturn(new PageImpl<>(List.of(cartoes)));
	}

	// ------------------------------------------------------------------ feed

	@Test
	void feedMostraOsCartoesComoNoMockup() throws Exception {
		listaCom(cartao("Macarrão cremoso da família", false, 31L));

		mvc.perform(get("/").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(view().name("feed"))
				.andExpect(content().string(containsString("Macarrão cremoso da família")))
				.andExpect(content().string(containsString("Compartilhou uma receita · há 18 minutos")))
				.andExpect(content().string(containsString("/autores/3")))
				.andExpect(content().string(containsString("/receitas/7/miniatura?v=31")))
				.andExpect(content().string(containsString("Serve 4 pessoas")))
				.andExpect(content().string(containsString("Vegetariana")))
				.andExpect(content().string(not(containsString("/receitas/7/editar"))))
				.andExpect(content().string(not(containsString("/receitas/7/excluir"))));
	}

	@Test
	void feedPedeAoServicoSemFiltroNenhum() throws Exception {
		mvc.perform(get("/").param("pagina", "2").with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isOk());

		ArgumentCaptor<FiltroReceitas> filtro = ArgumentCaptor.forClass(FiltroReceitas.class);
		verify(consultaService).buscar(filtro.capture(), eq(2), eq(USUARIO));
		assertThat(filtro.getValue().isVazio()).isTrue();
		assertThat(filtro.getValue().getAutorId()).isNull();
	}

	@Test
	void feedTemAsCategoriasComoAtalhoParaOExplorar() throws Exception {
		mvc.perform(get("/").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("/explorar?categoriaId=10")));
	}

	@Test
	void cartaoDaPropriaReceitaTemOMenuDeEditarEExcluirESemFotoNaoTemImagem() throws Exception {
		listaCom(cartao("Macarrão cremoso da família", true, null));

		mvc.perform(get("/").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("/receitas/7/editar")))
				.andExpect(content().string(containsString("popovertarget=\"confirmar-exclusao-7\"")))
				.andExpect(content().string(containsString("action=\"/receitas/7/excluir\"")))
				.andExpect(content().string(containsString("name=\"origem\" value=\"feed\"")))
				.andExpect(content().string(not(containsString("/miniatura"))));
	}

	@Test
	void feedVazioConvidaAPublicar() throws Exception {
		mvc.perform(get("/").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("Ainda não há receitas por aqui")));
	}

	/** Texto digitado pelo usuário nunca vira HTML, também nos cartões. */
	@Test
	void htmlNoTituloDoCartaoApareceComoTexto() throws Exception {
		listaCom(cartao("<script>alert('x')</script>", false, null));

		mvc.perform(get("/").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("&lt;script&gt;")))
				.andExpect(content().string(not(containsString("<script>alert"))));
	}

	// ------------------------------------------------------------------ explorar

	@Test
	void explorarRepassaTodosOsFiltrosDoEndereco() throws Exception {
		mvc.perform(get("/explorar").param("texto", "bolo").param("categoriaId", "10").param("ocasiaoId", "20")
				.param("caracteristicaIds", "30", "31").param("dificuldade", "MEDIA").param("tempoMaximo", "30")
				.param("pagina", "1").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(view().name("explorar"));

		ArgumentCaptor<FiltroReceitas> filtro = ArgumentCaptor.forClass(FiltroReceitas.class);
		verify(consultaService).buscar(filtro.capture(), eq(1), eq(USUARIO));
		assertThat(filtro.getValue().getTexto()).isEqualTo("bolo");
		assertThat(filtro.getValue().getCategoriaId()).isEqualTo(10L);
		assertThat(filtro.getValue().getOcasiaoId()).isEqualTo(20L);
		assertThat(filtro.getValue().getCaracteristicaIds()).containsExactly(30L, 31L);
		assertThat(filtro.getValue().getDificuldade()).isEqualTo(Dificuldade.MEDIA);
		assertThat(filtro.getValue().getTempoMaximo()).isEqualTo(30);
	}

	@Test
	void explorarSemFiltroAbreNormalmente() throws Exception {
		mvc.perform(get("/explorar").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("Nenhuma receita encontrada.")))
				.andExpect(content().string(not(containsString("Limpar filtros"))));
	}

	/** Endereço editado à mão com valor inválido: o filtro fica vazio, e a tela não quebra. */
	@Test
	void filtroInvalidoNoEnderecoEIgnorado() throws Exception {
		mvc.perform(get("/explorar").param("categoriaId", "abc").param("dificuldade", "IMPOSSIVEL")
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk());

		ArgumentCaptor<FiltroReceitas> filtro = ArgumentCaptor.forClass(FiltroReceitas.class);
		verify(consultaService).buscar(filtro.capture(), eq(0), eq(USUARIO));
		assertThat(filtro.getValue().getCategoriaId()).isNull();
		assertThat(filtro.getValue().getDificuldade()).isNull();
	}

	@Test
	void explorarNaoAceitaFiltroDeAutorPeloEndereco() throws Exception {
		mvc.perform(get("/explorar").param("autorId", "3").with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isOk());

		ArgumentCaptor<FiltroReceitas> filtro = ArgumentCaptor.forClass(FiltroReceitas.class);
		verify(consultaService).buscar(filtro.capture(), anyInt(), any());
		assertThat(filtro.getValue().getAutorId()).isNull();
	}

	@Test
	void trocaDePaginaNoExplorarLevaOsFiltrosJunto() throws Exception {
		when(consultaService.buscar(any(), anyInt(), any())).thenReturn(
				new PageImpl<>(List.of(cartao("Bolo de fubá", false, null)), PageRequest.of(0, 10), 25));

		mvc.perform(get("/explorar").param("texto", "bolo").param("caracteristicaIds", "30")
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("25 receitas encontradas.")))
				.andExpect(content().string(containsString("name=\"texto\" value=\"bolo\"")))
				.andExpect(content().string(containsString("name=\"caracteristicaIds\" value=\"30\"")))
				.andExpect(content().string(containsString("Página 1 de 3")))
				.andExpect(content().string(containsString("Limpar filtros")));
	}

	// ------------------------------------------------------------------ autor

	@Test
	void paginaDoAutorMostraONomeEFiltraPeloAutor() throws Exception {
		when(consultaService.perfilDoAutor(3L))
				.thenReturn(new PerfilAutor(3L, "Mariana Alves", "MA", LocalDateTime.of(2026, 12, 1, 9, 0)));
		listaCom(cartao("Macarrão cremoso da família", false, null));

		mvc.perform(get("/autores/3").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(view().name("autor")).andExpect(content().string(containsString("Mariana Alves")))
				.andExpect(content().string(containsString("Na comunidade desde")))
				.andExpect(content().string(containsString("1 receita publicada")));

		ArgumentCaptor<FiltroReceitas> filtro = ArgumentCaptor.forClass(FiltroReceitas.class);
		verify(consultaService).buscar(filtro.capture(), eq(0), eq(USUARIO));
		assertThat(filtro.getValue().getAutorId()).isEqualTo(3L);
	}

	@Test
	void autorInexistenteOuDesativadoResponde404() throws Exception {
		when(consultaService.perfilDoAutor(99L)).thenThrow(new RegistroNaoEncontradoException("Autor não encontrado."));

		mvc.perform(get("/autores/99").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isNotFound());
	}

	// ------------------------------------------------------------------ visitante

	@Test
	void visitanteNaoVeNadaDaComunidade() throws Exception {
		mvc.perform(get("/")).andExpect(redirectedUrl("/login"));
		mvc.perform(get("/explorar").param("texto", "bolo")).andExpect(redirectedUrl("/login"));
		mvc.perform(get("/autores/3")).andExpect(redirectedUrl("/login"));
	}
}
