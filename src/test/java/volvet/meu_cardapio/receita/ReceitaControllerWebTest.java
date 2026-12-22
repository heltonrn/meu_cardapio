package volvet.meu_cardapio.receita;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasProperty;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.apoio.TesteWeb;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;
import volvet.meu_cardapio.ingrediente.Ingrediente;
import volvet.meu_cardapio.ocasiao.Ocasiao;
import volvet.meu_cardapio.unidade.UnidadeMedida;

/**
 * Telas de receita e de moderação. O ReceitaService é simulado (as regras dele
 * estão em ReceitaServiceTest); aqui se confere o que o controller faz com
 * cada resposta do serviço, e o Thymeleaf renderiza as telas de verdade.
 *
 * Nos testes, o usuário comum logado tem id 1 e o administrador tem id 2
 * (ver DadosTeste).
 */
@WebMvcTest(controllers = { ReceitaController.class, ReceitaAdminController.class })
@TesteWeb
class ReceitaControllerWebTest {

	private static final long USUARIO = 1L;

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private ReceitaService receitaService;

	/** O ReceitaController pergunta a ele se a receita tem foto; simulado, responde que não. */
	@MockitoBean
	private FotoReceitaService fotoService;

	/** O formulário precisa das opções das listas; sem isto o simulado devolveria null. */
	@BeforeEach
	void opcoesDoFormulario() {
		Categoria massas = new Categoria();
		massas.setId(10L);
		massas.setNome("Massas");
		massas.setIcone("🍝");
		Ocasiao almoco = new Ocasiao();
		almoco.setId(20L);
		almoco.setNome("Almoço");
		Ingrediente farinha = new Ingrediente();
		farinha.setId(40L);
		farinha.setNome("Farinha de trigo");
		UnidadeMedida xicara = new UnidadeMedida();
		xicara.setId(50L);
		xicara.setNome("Xícara");
		xicara.setAbreviacao("xíc.");

		when(receitaService.opcoes(any()))
				.thenReturn(new OpcoesReceita(List.of(massas), List.of(), List.of(almoco), List.of(farinha),
						List.of(xicara)));
	}

	private static ReceitaDetalhe detalhe(String titulo, boolean doAutor, boolean paraModerador, boolean oculta) {
		return ReceitaDetalhe.builder().id(7L).titulo(titulo).descricao("Prática e saborosa.")
				.modoPreparo("Cozinhe o macarrão.\nSirva quente.").tempoPreparoMinutos(30).dificuldade("Fácil")
				.rendimentoPorcoes(4).categoria("🍝 Massas").autor("Maria Clara Alves")
				.publicadaEm(LocalDateTime.of(2026, 12, 22, 12, 0)).oculta(oculta)
				.caracteristicas(List.of("Vegetariana")).ocasioes(List.of("Almoço"))
				.ingredientes(List.of("2 xíc. de Farinha de trigo", "Sal a gosto")).doAutor(doAutor)
				.paraModerador(paraModerador).build();
	}

	/** Um envio com todos os campos obrigatórios e um ingrediente (2 xícaras). */
	private static MockHttpServletRequestBuilder envioValido(String endereco) {
		return envioComQuantidade(endereco, "2");
	}

	private static MockHttpServletRequestBuilder envioComQuantidade(String endereco, String quantidade) {
		return post(endereco).with(csrf()).with(user(DadosTeste.usuarioComumLogado()))
				.param("titulo", "Macarrão cremoso").param("modoPreparo", "Cozinhe o macarrão.")
				.param("tempoPreparoMinutos", "30").param("dificuldade", "FACIL").param("rendimentoPorcoes", "4")
				.param("categoriaId", "10").param("ocasiaoIds", "20").param("itens[0].ingredienteId", "40")
				.param("itens[0].quantidade", quantidade).param("itens[0].unidadeMedidaId", "50");
	}

	// ------------------------------------------------------------------ formulário

	@Test
	void receitaNovaAbreComCincoLinhasDeIngrediente() throws Exception {
		mvc.perform(get("/receitas/nova").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(view().name("receitas/form"))
				.andExpect(model().attribute("formulario", hasProperty("itens", hasSize(5))))
				.andExpect(content().string(containsString("Farinha de trigo")));
	}

	@Test
	void maisLinhasVoltaParaATelaSemValidarNemPublicar() throws Exception {
		mvc.perform(post("/receitas").with(csrf()).with(user(DadosTeste.usuarioComumLogado()))
				.param("maisLinhas", "1").param("titulo", "").param("itens[0].ingredienteId", "40"))
				.andExpect(status().isOk()).andExpect(view().name("receitas/form"))
				.andExpect(model().attribute("formulario", hasProperty("itens", hasSize(4))))
				.andExpect(model().attributeHasNoErrors("formulario"));

		verify(receitaService, never()).publicar(any(), any());
	}

	@Test
	void envioValidoPublicaComoOUsuarioLogadoEAbreAReceita() throws Exception {
		Receita publicada = new Receita();
		publicada.setId(7L);
		when(receitaService.publicar(any(), eq(USUARIO))).thenReturn(publicada);

		mvc.perform(envioValido("/receitas")).andExpect(redirectedUrl("/receitas/7"))
				.andExpect(flash().attribute("mensagem", "Receita publicada."));

		verify(receitaService).publicar(any(ReceitaFormulario.class), eq(USUARIO));
	}

	@Test
	void camposObrigatoriosVaziosVoltamParaATelaENaoPublicam() throws Exception {
		mvc.perform(post("/receitas").with(csrf()).with(user(DadosTeste.usuarioComumLogado())).param("titulo", " "))
				.andExpect(status().isOk()).andExpect(view().name("receitas/form"))
				.andExpect(model().attributeHasFieldErrors("formulario", "titulo", "modoPreparo",
						"tempoPreparoMinutos", "dificuldade", "rendimentoPorcoes", "categoriaId", "ocasiaoIds"));

		verify(receitaService, never()).publicar(any(), any());
	}

	@Test
	void quantidadeQueNaoENumeroViraErroNoCampoDaLinha() throws Exception {
		mvc.perform(envioComQuantidade("/receitas", "duas")).andExpect(status().isOk())
				.andExpect(model().attributeHasFieldErrors("formulario", "itens[0].quantidade"));

		verify(receitaService, never()).publicar(any(), any());
	}

	@Test
	void regraDeNegocioApareceNoTopoDoFormulario() throws Exception {
		when(receitaService.publicar(any(), any()))
				.thenThrow(new RegraDeNegocioException("O ingrediente \"Sal\" aparece mais de uma vez."));

		mvc.perform(envioValido("/receitas")).andExpect(status().isOk()).andExpect(view().name("receitas/form"))
				.andExpect(model().attributeHasErrors("formulario"))
				.andExpect(content().string(containsString("aparece mais de uma vez")));
	}

	// ------------------------------------------------------------------ detalhe

	@Test
	void autorVeOsBotoesDeEditarEExcluir() throws Exception {
		when(receitaService.detalhar(7L, USUARIO, false)).thenReturn(detalhe("Macarrão cremoso", true, false, false));

		mvc.perform(get("/receitas/7").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(view().name("receitas/detalhe"))
				.andExpect(content().string(containsString("Macarrão cremoso")))
				.andExpect(content().string(containsString("Sal a gosto")))
				.andExpect(content().string(containsString("Excluir receita")))
				.andExpect(content().string(not(containsString("moderação)"))));
	}

	@Test
	void outroUsuarioNaoVeBotoesDeAcao() throws Exception {
		when(receitaService.detalhar(7L, USUARIO, false)).thenReturn(detalhe("Macarrão cremoso", false, false, false));

		mvc.perform(get("/receitas/7").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(not(containsString("Excluir receita"))))
				.andExpect(content().string(not(containsString("/receitas/7/editar"))));
	}

	@Test
	void administradorVeOBotaoDeModeracao() throws Exception {
		when(receitaService.detalhar(7L, 2L, true)).thenReturn(detalhe("Macarrão cremoso", false, true, false));

		mvc.perform(get("/receitas/7").with(user(DadosTeste.administradorLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("Ocultar (moderação)")));
	}

	/** Texto digitado pelo usuário nunca vira HTML: o th:text escapa os sinais de menor e maior. */
	@Test
	void htmlDigitadoNoTituloApareceComoTextoENaoEExecutado() throws Exception {
		when(receitaService.detalhar(7L, USUARIO, false))
				.thenReturn(detalhe("<script>alert('x')</script>", false, false, false));

		mvc.perform(get("/receitas/7").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("&lt;script&gt;")))
				.andExpect(content().string(not(containsString("<script>alert"))));
	}

	@Test
	void receitaInexistenteOuOcultaParaQuemNaoPodeVerResponde404() throws Exception {
		when(receitaService.detalhar(anyLong(), anyLong(), anyBoolean()))
				.thenThrow(new RegistroNaoEncontradoException("Receita não encontrada."));

		mvc.perform(get("/receitas/99").with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isNotFound());
	}

	// ------------------------------------------------------------------ editar e excluir

	@Test
	void edicaoValidaSalvaEVoltaParaAReceita() throws Exception {
		mvc.perform(envioValido("/receitas/7")).andExpect(redirectedUrl("/receitas/7"))
				.andExpect(flash().attribute("mensagem", "Receita atualizada."));

		verify(receitaService).editar(eq(7L), any(ReceitaFormulario.class), eq(USUARIO));
	}

	@Test
	void quemNaoEOAutorRecebeAcessoNegadoAoAbrirAEdicao() throws Exception {
		when(receitaService.formularioDe(7L, USUARIO)).thenThrow(new AccessDeniedException("Só o autor."));

		mvc.perform(get("/receitas/7/editar").with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isForbidden());
	}

	@Test
	void excluirChamaOServicoComOUsuarioLogadoEVoltaParaMinhasReceitas() throws Exception {
		mvc.perform(post("/receitas/7/excluir").with(csrf()).with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(redirectedUrl("/receitas/minhas"))
				.andExpect(flash().attribute("mensagem", "Receita excluída."));

		verify(receitaService).excluir(7L, USUARIO);
	}

	@ParameterizedTest
	@CsvSource({ "feed, /", "explorar, /explorar", "autor, /autores/1" })
	void excluirPeloCartaoVoltaParaATelaDeOrigem(String origem, String destino) throws Exception {
		mvc.perform(post("/receitas/7/excluir").param("origem", origem).with(csrf())
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(redirectedUrl(destino))
				.andExpect(flash().attribute("mensagem", "Receita excluída."));
	}

	/** A origem é um nome de tela, nunca um endereço: valor estranho cai no destino padrão. */
	@Test
	void origemDesconhecidaNaoViraEnderecoDeRedirecionamento() throws Exception {
		mvc.perform(post("/receitas/7/excluir").param("origem", "https://site-de-fora.example").with(csrf())
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(redirectedUrl("/receitas/minhas"));
	}

	@Test
	void excluirSemTokenCsrfERecusado() throws Exception {
		mvc.perform(post("/receitas/7/excluir").with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isForbidden());

		verify(receitaService, never()).excluir(any(), any());
	}

	@Test
	void minhasReceitasListaAsDoUsuarioLogado() throws Exception {
		when(receitaService.minhas(eq(USUARIO), anyInt())).thenReturn(new PageImpl<>(List.of(new ReceitaResumo(7L,
				"Macarrão cremoso", "Massas", "Maria Clara Alves", LocalDateTime.of(2026, 12, 22, 12, 0), true))));

		mvc.perform(get("/receitas/minhas").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(view().name("receitas/minhas"))
				.andExpect(content().string(containsString("Oculta pela moderação")));
	}

	@Test
	void visitanteVaiParaOLogin() throws Exception {
		mvc.perform(get("/receitas/nova")).andExpect(redirectedUrl("/login"));
		mvc.perform(get("/receitas/7")).andExpect(redirectedUrl("/login"));
	}

	// ------------------------------------------------------------------ moderação

	@Test
	void administradorVeTodasAsReceitas() throws Exception {
		when(receitaService.todas(anyInt())).thenReturn(new PageImpl<>(List.of(new ReceitaResumo(7L,
				"Macarrão cremoso", "Massas", "Maria Clara Alves", LocalDateTime.of(2026, 12, 22, 12, 0), false))));

		mvc.perform(get("/admin/receitas").with(user(DadosTeste.administradorLogado()))).andExpect(status().isOk())
				.andExpect(view().name("admin/receitas/lista"))
				.andExpect(content().string(containsString("Maria Clara Alves")));
	}

	@Test
	void administradorOcultaUmaReceita() throws Exception {
		mvc.perform(post("/admin/receitas/7/situacao").param("situacao", "OCULTA").with(csrf())
				.with(user(DadosTeste.administradorLogado()))).andExpect(redirectedUrl("/admin/receitas"))
				.andExpect(flash().attribute("mensagem", "Receita ocultada."));

		verify(receitaService).alterarSituacao(7L, SituacaoReceita.OCULTA);
	}

	@Test
	void usuarioComumNaoModera() throws Exception {
		mvc.perform(get("/admin/receitas").with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isForbidden());
		mvc.perform(post("/admin/receitas/7/situacao").param("situacao", "OCULTA").with(csrf())
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isForbidden());

		verify(receitaService, never()).alterarSituacao(any(), any());
	}
}
