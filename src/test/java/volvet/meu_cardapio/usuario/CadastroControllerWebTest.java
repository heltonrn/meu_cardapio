package volvet.meu_cardapio.usuario;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import volvet.meu_cardapio.apoio.TesteWeb;

/**
 * Tela de cadastro: o que o controller faz com um formulário válido e com cada
 * tipo de formulário inválido. O UsuarioService é simulado; as regras dele são
 * testadas em UsuarioServiceTest.
 */
@WebMvcTest(controllers = CadastroController.class)
@TesteWeb
class CadastroControllerWebTest {

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private UsuarioService usuarioService;

	/** Um envio válido; cada teste troca só o campo que quer estragar. */
	private static MockHttpServletRequestBuilder envio(String nome, String email, String senha,
			String confirmacaoSenha) {
		return post("/cadastro").with(csrf()).param("nome", nome).param("email", email).param("senha", senha)
				.param("confirmacaoSenha", confirmacaoSenha);
	}

	@Test
	void formularioValidoCadastraEVaiParaOLogin() throws Exception {
		mvc.perform(envio("Maria Alves", "maria@exemplo.com", "senha-segura", "senha-segura"))
				.andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/login?cadastrado"));

		verify(usuarioService).cadastrar(any(CadastroFormulario.class));
	}

	@Test
	void senhaCurtaVoltaParaATelaENaoCadastra() throws Exception {
		mvc.perform(envio("Maria Alves", "maria@exemplo.com", "curta", "curta")).andExpect(status().isOk())
				.andExpect(view().name("cadastro"))
				.andExpect(model().attributeHasFieldErrors("formulario", "senha"));

		verify(usuarioService, never()).cadastrar(any());
	}

	@Test
	void senhasDiferentesVoltamParaATelaENaoCadastram() throws Exception {
		mvc.perform(envio("Maria Alves", "maria@exemplo.com", "senha-segura", "outra-senha"))
				.andExpect(status().isOk()).andExpect(view().name("cadastro"))
				.andExpect(model().attributeHasFieldErrors("formulario", "senhasIguais"));

		verify(usuarioService, never()).cadastrar(any());
	}

	@Test
	void emailInvalidoENomeVazioVoltamParaATela() throws Exception {
		mvc.perform(envio("  ", "isto-nao-e-email", "senha-segura", "senha-segura")).andExpect(status().isOk())
				.andExpect(view().name("cadastro"))
				.andExpect(model().attributeHasFieldErrors("formulario", "nome", "email"));

		verify(usuarioService, never()).cadastrar(any());
	}

	@Test
	void emailJaCadastradoVoltaParaATelaComErroNoCampo() throws Exception {
		when(usuarioService.cadastrar(any())).thenThrow(new EmailEmUsoException());

		mvc.perform(envio("Maria Alves", "maria@exemplo.com", "senha-segura", "senha-segura"))
				.andExpect(status().isOk()).andExpect(view().name("cadastro"))
				.andExpect(model().attributeHasFieldErrors("formulario", "email"));
	}

	@Test
	void envioSemTokenCsrfERecusado() throws Exception {
		mvc.perform(post("/cadastro").param("nome", "Maria Alves").param("email", "maria@exemplo.com")
				.param("senha", "senha-segura").param("confirmacaoSenha", "senha-segura"))
				.andExpect(status().isForbidden());

		verify(usuarioService, never()).cadastrar(any());
	}

	/**
	 * Mesmo que alguém acrescente o campo "perfil" na requisição, o formulário
	 * não tem esse campo: o valor é ignorado e o cadastro segue como usuário
	 * comum (quem define o perfil é o UsuarioService).
	 */
	@Test
	void campoPerfilEnviadoPorForaEIgnorado() throws Exception {
		mvc.perform(envio("Maria Alves", "maria@exemplo.com", "senha-segura", "senha-segura").param("perfil",
				"ADMINISTRADOR")).andExpect(redirectedUrl("/login?cadastrado"));

		verify(usuarioService).cadastrar(any(CadastroFormulario.class));
	}
}
