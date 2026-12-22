package volvet.meu_cardapio.ingrediente;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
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

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.apoio.TesteWeb;
import volvet.meu_cardapio.compartilhado.excecao.NomeEmUsoException;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;

/**
 * Telas administrativas de ingredientes. Os outros quatro cadastros seguem o
 * mesmo desenho; este teste é o modelo de como o controller deve se comportar.
 * O IngredienteService é simulado (as regras dele estão em IngredienteServiceTest).
 */
@WebMvcTest(controllers = IngredienteAdminController.class)
@TesteWeb
class IngredienteAdminControllerWebTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private IngredienteService service;

	private static Ingrediente ingrediente(long id, String nome, boolean ativo) {
		Ingrediente ingrediente = new Ingrediente();
		ingrediente.setId(id);
		ingrediente.setNome(nome);
		ingrediente.setAtivo(ativo);
		return ingrediente;
	}

	@Test
	void listaMostraAtivosEInativos() throws Exception {
		when(service.listar(any(), anyInt())).thenReturn(
				new PageImpl<>(List.of(ingrediente(1L, "Farinha de trigo", true), ingrediente(2L, "Sal", false))));

		mvc.perform(get("/admin/ingredientes").with(user(DadosTeste.administradorLogado())))
				.andExpect(status().isOk()).andExpect(view().name("admin/ingredientes/lista"));
	}

	@Test
	void buscaEPaginaSaoRepassadasAoServico() throws Exception {
		when(service.listar(any(), anyInt())).thenReturn(new PageImpl<>(List.of()));

		mvc.perform(get("/admin/ingredientes").param("busca", "far").param("pagina", "2")
				.with(user(DadosTeste.administradorLogado()))).andExpect(status().isOk());

		verify(service).listar("far", 2);
	}

	@Test
	void paginaQueNaoENumeroAbreAPrimeiraPagina() throws Exception {
		when(service.listar(any(), anyInt())).thenReturn(new PageImpl<>(List.of()));

		mvc.perform(get("/admin/ingredientes").param("pagina", "abc").with(user(DadosTeste.administradorLogado())))
				.andExpect(status().isOk());

		verify(service).listar("", 0);
	}

	/** Com mais de uma página, a tela mostra os controles e o total (o Thymeleaf renderiza de verdade). */
	@Test
	void listaComVariasPaginasMostraOsControles() throws Exception {
		when(service.listar(any(), anyInt())).thenReturn(new PageImpl<>(
				List.of(ingrediente(1L, "Farinha de trigo", true)), PageRequest.of(1, 10), 25));

		mvc.perform(get("/admin/ingredientes").param("pagina", "1").with(user(DadosTeste.administradorLogado())))
				.andExpect(status().isOk()).andExpect(content().string(containsString("Página 2 de 3")))
				.andExpect(content().string(containsString("25 ingredientes")));
	}

	@Test
	void cadastroValidoGravaEVoltaParaAListaComMensagem() throws Exception {
		mvc.perform(post("/admin/ingredientes").param("nome", "Fubá").with(csrf())
				.with(user(DadosTeste.administradorLogado())))
				.andExpect(redirectedUrl("/admin/ingredientes"))
				.andExpect(flash().attribute("mensagem", "Ingrediente cadastrado."));

		verify(service).cadastrar(any(IngredienteFormulario.class));
	}

	@Test
	void nomeVazioVoltaParaOFormularioENaoGrava() throws Exception {
		mvc.perform(post("/admin/ingredientes").param("nome", "   ").with(csrf())
				.with(user(DadosTeste.administradorLogado()))).andExpect(status().isOk())
				.andExpect(view().name("admin/ingredientes/form"))
				.andExpect(model().attributeHasFieldErrors("formulario", "nome"));

		verify(service, never()).cadastrar(any());
	}

	@Test
	void nomeRepetidoVoltaParaOFormularioComErroNoCampo() throws Exception {
		when(service.cadastrar(any())).thenThrow(new NomeEmUsoException("Já existe um ingrediente com este nome."));

		mvc.perform(post("/admin/ingredientes").param("nome", "Sal").with(csrf())
				.with(user(DadosTeste.administradorLogado()))).andExpect(status().isOk())
				.andExpect(view().name("admin/ingredientes/form"))
				.andExpect(model().attributeHasFieldErrors("formulario", "nome"));
	}

	@Test
	void telaDeEdicaoAbrePreenchida() throws Exception {
		IngredienteFormulario formulario = new IngredienteFormulario();
		formulario.setNome("Sal");
		when(service.formularioDe(7L)).thenReturn(formulario);

		mvc.perform(get("/admin/ingredientes/7/editar").with(user(DadosTeste.administradorLogado())))
				.andExpect(status().isOk()).andExpect(view().name("admin/ingredientes/form"))
				.andExpect(model().attribute("acao", "/admin/ingredientes/7"))
				.andExpect(model().attribute("idRegistro", 7L));
	}

	@Test
	void telaDeCadastroNovoNaoTemId() throws Exception {
		mvc.perform(get("/admin/ingredientes/novo").with(user(DadosTeste.administradorLogado())))
				.andExpect(status().isOk()).andExpect(model().attribute("acao", "/admin/ingredientes"))
				.andExpect(model().attributeDoesNotExist("idRegistro"));
	}

	@Test
	void edicaoDeIdInexistenteResponde404() throws Exception {
		when(service.formularioDe(99L)).thenThrow(new RegistroNaoEncontradoException("Ingrediente não encontrado."));

		mvc.perform(get("/admin/ingredientes/99/editar").with(user(DadosTeste.administradorLogado())))
				.andExpect(status().isNotFound());
	}

	@Test
	void edicaoValidaGravaEVoltaParaALista() throws Exception {
		mvc.perform(post("/admin/ingredientes/7").param("nome", "Sal grosso").with(csrf())
				.with(user(DadosTeste.administradorLogado())))
				.andExpect(redirectedUrl("/admin/ingredientes"))
				.andExpect(flash().attribute("mensagem", "Ingrediente atualizado."));

		verify(service).editar(eq(7L), any(IngredienteFormulario.class));
	}

	@Test
	void inativarChamaOServicoEVoltaParaALista() throws Exception {
		mvc.perform(post("/admin/ingredientes/7/situacao").param("ativo", "false").with(csrf())
				.with(user(DadosTeste.administradorLogado())))
				.andExpect(redirectedUrl("/admin/ingredientes"))
				.andExpect(flash().attribute("mensagem", "Ingrediente inativado."));

		verify(service).alterarSituacao(7L, false);
	}

	// ------------------------------------------------------------------ quem não pode

	@Test
	void usuarioComumNaoCadastraIngrediente() throws Exception {
		mvc.perform(post("/admin/ingredientes").param("nome", "Fubá").with(csrf())
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isForbidden());

		verify(service, never()).cadastrar(any());
	}

	@Test
	void usuarioComumNaoInativaIngrediente() throws Exception {
		mvc.perform(post("/admin/ingredientes/7/situacao").param("ativo", "false").with(csrf())
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isForbidden());

		verify(service, never()).alterarSituacao(any(), anyBoolean());
	}

	@Test
	void envioSemTokenCsrfERecusado() throws Exception {
		mvc.perform(post("/admin/ingredientes").param("nome", "Fubá").with(user(DadosTeste.administradorLogado())))
				.andExpect(status().isForbidden());

		verify(service, never()).cadastrar(any());
	}
}
