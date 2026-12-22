package volvet.meu_cardapio.seguranca;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.apoio.TesteWeb;
import volvet.meu_cardapio.feed.FeedController;
import volvet.meu_cardapio.receita.OpcoesFiltro;
import volvet.meu_cardapio.receita.ReceitaConsultaService;
import volvet.meu_cardapio.usuario.CadastroController;
import volvet.meu_cardapio.usuario.UsuarioService;

/**
 * Quem entra em cada rota, usando a SecurityConfig de verdade.
 *
 * É o teste que protege a regra mais importante do projeto: visitante não vê
 * nada da comunidade. Se alguém liberar uma rota por engano na SecurityConfig,
 * este teste falha.
 *
 * @WebMvcTest sobe só a parte web (controllers, segurança e telas), sem banco
 * de dados. Por isso roda rápido e não depende do PostgreSQL.
 */
@WebMvcTest(controllers = { LoginController.class, FeedController.class, CadastroController.class,
		RecuperacaoSenhaController.class })
@TesteWeb
class SegurancaRotasWebTest {

	@Autowired
	private MockMvc mvc;

	/** O CadastroController depende dele; aqui é só um simulado. */
	@MockitoBean
	private UsuarioService usuarioService;

	/** O FeedController depende dele; simulado, devolve um feed vazio. */
	@MockitoBean
	private ReceitaConsultaService consultaService;

	@BeforeEach
	void feedVazio() {
		when(consultaService.buscar(any(), anyInt(), any())).thenReturn(Page.empty());
		when(consultaService.opcoesDeFiltro()).thenReturn(new OpcoesFiltro(List.of(), List.of(), List.of()));
	}

	// ------------------------------------------------------------------ visitante (sem login)

	@ParameterizedTest
	@ValueSource(strings = { "/login", "/cadastro", "/esqueci-senha" })
	void visitanteAbreAsTelasPublicas(String rota) throws Exception {
		mvc.perform(get(rota)).andExpect(status().isOk());
	}

	@Test
	void visitanteCarregaOCssDasTelasPublicas() throws Exception {
		mvc.perform(get("/css/meu-cardapio.css")).andExpect(status().isOk());
	}

	/**
	 * Negado por padrão: o feed, rotas que ainda nem existem e até uma rota
	 * inventada levam o visitante para o login.
	 */
	@ParameterizedTest
	@ValueSource(strings = { "/", "/receitas", "/receitas/1", "/explorar", "/perfil/1", "/admin/ingredientes",
			"/rota-que-nao-existe" })
	void visitanteVaiParaOLoginEmQualquerOutraRota(String rota) throws Exception {
		mvc.perform(get(rota)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
	}

	@Test
	void loginComDadosErradosVoltaParaATelaComAviso() throws Exception {
		mvc.perform(post("/login").with(csrf()).param("email", "ninguem@exemplo.com").param("senha", "errada"))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?erro"));
	}

	@Test
	void loginSemTokenCsrfERecusado() throws Exception {
		mvc.perform(post("/login").param("email", "ninguem@exemplo.com").param("senha", "errada"))
				.andExpect(status().isForbidden());
	}

	// ------------------------------------------------------------------ usuário comum logado

	@Test
	void logadoAbreOFeed() throws Exception {
		mvc.perform(get("/").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(view().name("feed"));
	}

	@ParameterizedTest
	@ValueSource(strings = { "/login", "/cadastro" })
	void logadoNaoVeLoginNemCadastroDeNovo(String rota) throws Exception {
		mvc.perform(get(rota).with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().is3xxRedirection())
				.andExpect(redirectedUrl("/"));
	}

	@Test
	void logadoSaiEVoltaParaOLogin() throws Exception {
		mvc.perform(post("/logout").with(user(DadosTeste.usuarioComumLogado())).with(csrf()))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?saiu"));
	}

	// ------------------------------------------------------------------ área administrativa

	@Test
	void usuarioComumNaoEntraNaAreaAdministrativa() throws Exception {
		mvc.perform(get("/admin/tela-que-nao-existe").with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isForbidden());
	}

	/**
	 * A tela não existe, então a resposta é 404. O que importa aqui é que
	 * NÃO é 403: a segurança deixou o administrador passar.
	 */
	@Test
	void administradorPassaPelaSegurancaDaAreaAdministrativa() throws Exception {
		mvc.perform(get("/admin/tela-que-nao-existe").with(user(DadosTeste.administradorLogado())))
				.andExpect(status().isNotFound());
	}
}
