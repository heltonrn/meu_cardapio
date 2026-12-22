package volvet.meu_cardapio.administracao;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.apoio.TesteWeb;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentarAdminController;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentarService;
import volvet.meu_cardapio.categoria.CategoriaAdminController;
import volvet.meu_cardapio.categoria.CategoriaService;
import volvet.meu_cardapio.ingrediente.IngredienteAdminController;
import volvet.meu_cardapio.ingrediente.IngredienteService;
import volvet.meu_cardapio.ocasiao.OcasiaoAdminController;
import volvet.meu_cardapio.ocasiao.OcasiaoService;
import volvet.meu_cardapio.unidade.UnidadeMedidaAdminController;
import volvet.meu_cardapio.unidade.UnidadeMedidaService;

/**
 * Toda a área administrativa, de uma vez: quem entra em cada tela.
 *
 * Também serve de teste de "fumaça" das telas: para o administrador, cada
 * lista e cada formulário precisa abrir sem erro (o Thymeleaf renderiza a
 * página de verdade).
 */
@WebMvcTest(controllers = { AdminController.class, CategoriaAdminController.class,
		CaracteristicaAlimentarAdminController.class, OcasiaoAdminController.class,
		IngredienteAdminController.class, UnidadeMedidaAdminController.class })
@TesteWeb
class AreaAdministrativaWebTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private CategoriaService categoriaService;

	@MockitoBean
	private CaracteristicaAlimentarService caracteristicaAlimentarService;

	@MockitoBean
	private OcasiaoService ocasiaoService;

	@MockitoBean
	private IngredienteService ingredienteService;

	@MockitoBean
	private UnidadeMedidaService unidadeMedidaService;

	/** Sem isto, os simulados devolveriam null e as listas não teriam o que mostrar. */
	@BeforeEach
	void listasVazias() {
		when(categoriaService.listar(any(), anyInt())).thenReturn(Page.empty());
		when(caracteristicaAlimentarService.listar(any(), anyInt())).thenReturn(Page.empty());
		when(ocasiaoService.listar(any(), anyInt())).thenReturn(Page.empty());
		when(ingredienteService.listar(any(), anyInt())).thenReturn(Page.empty());
		when(unidadeMedidaService.listar(any(), anyInt())).thenReturn(Page.empty());
	}

	@ParameterizedTest
	@ValueSource(strings = { "/admin", "/admin/categorias", "/admin/categorias/novo", "/admin/caracteristicas",
			"/admin/caracteristicas/novo", "/admin/ocasioes", "/admin/ocasioes/novo", "/admin/ingredientes",
			"/admin/ingredientes/novo", "/admin/unidades", "/admin/unidades/novo" })
	void administradorAbreCadaTela(String rota) throws Exception {
		mvc.perform(get(rota).with(user(DadosTeste.administradorLogado()))).andExpect(status().isOk());
	}

	@ParameterizedTest
	@ValueSource(strings = { "/admin", "/admin/categorias", "/admin/categorias/novo", "/admin/caracteristicas",
			"/admin/ocasioes", "/admin/ingredientes", "/admin/ingredientes/novo", "/admin/unidades" })
	void usuarioComumRecebeAcessoNegado(String rota) throws Exception {
		mvc.perform(get(rota).with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isForbidden());
	}

	@ParameterizedTest
	@ValueSource(strings = { "/admin", "/admin/categorias", "/admin/ingredientes", "/admin/unidades/novo" })
	void visitanteVaiParaOLogin(String rota) throws Exception {
		mvc.perform(get(rota)).andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login"));
	}
}
