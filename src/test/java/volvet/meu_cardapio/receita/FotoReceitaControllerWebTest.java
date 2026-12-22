package volvet.meu_cardapio.receita;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.apoio.TesteWeb;
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;

/**
 * Envio e exibição da foto da receita. Os serviços são simulados (as regras
 * estão em FotoReceitaServiceTest e ProcessadorDeImagemTest).
 *
 * Nos testes, o usuário comum logado tem id 1 (ver DadosTeste).
 */
@WebMvcTest(controllers = { FotoReceitaController.class, ReceitaController.class })
@TesteWeb
class FotoReceitaControllerWebTest {

	private static final long USUARIO = 1L;
	private static final byte[] BYTES = { 10, 20, 30 };

	@Autowired
	private MockMvc mvc;

	@MockitoBean
	private FotoReceitaService fotoService;

	@MockitoBean
	private ReceitaService receitaService;

	private static MockMultipartFile arquivo() {
		return new MockMultipartFile("arquivo", "foto.png", "image/png", BYTES);
	}

	private static ReceitaDetalhe detalhe(boolean doAutor) {
		return ReceitaDetalhe.builder().id(7L).titulo("Macarrão cremoso").modoPreparo("Cozinhe.")
				.tempoPreparoMinutos(30).dificuldade("Fácil").rendimentoPorcoes(4).categoria("Massas")
				.autor("Maria Clara Alves").publicadaEm(LocalDateTime.of(2026, 12, 22, 12, 0))
				.caracteristicas(List.of()).ocasioes(List.of("Almoço")).ingredientes(List.of("Sal a gosto"))
				.doAutor(doAutor).build();
	}

	// ------------------------------------------------------------------ enviar e remover

	@Test
	void envioValidoGravaComoOUsuarioLogadoEVoltaParaAReceita() throws Exception {
		mvc.perform(multipart("/receitas/7/foto").file(arquivo()).with(csrf())
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(redirectedUrl("/receitas/7"))
				.andExpect(flash().attribute("mensagem", "Foto enviada."));

		verify(fotoService).salvar(7L, USUARIO, BYTES);
	}

	@Test
	void arquivoRecusadoVoltaParaAReceitaComAMensagemDeErro() throws Exception {
		doThrow(new RegraDeNegocioException("O arquivo enviado não é uma imagem.")).when(fotoService).salvar(any(),
				any(), any());

		mvc.perform(multipart("/receitas/7/foto").file(arquivo()).with(csrf())
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(redirectedUrl("/receitas/7"))
				.andExpect(flash().attribute("erro", "O arquivo enviado não é uma imagem."));
	}

	@Test
	void quemNaoEOAutorRecebeAcessoNegadoAoEnviar() throws Exception {
		doThrow(new AccessDeniedException("Só o autor.")).when(fotoService).salvar(any(), any(), any());

		mvc.perform(multipart("/receitas/7/foto").file(arquivo()).with(csrf())
				.with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isForbidden());
	}

	@Test
	void envioSemTokenCsrfERecusado() throws Exception {
		mvc.perform(multipart("/receitas/7/foto").file(arquivo()).with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isForbidden());

		verify(fotoService, never()).salvar(any(), any(), any());
	}

	@Test
	void removerChamaOServicoEVoltaParaAReceita() throws Exception {
		mvc.perform(post("/receitas/7/foto/remover").with(csrf()).with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(redirectedUrl("/receitas/7")).andExpect(flash().attribute("mensagem", "Foto removida."));

		verify(fotoService).remover(7L, USUARIO);
	}

	// ------------------------------------------------------------------ exibir

	@Test
	void fotoSaiComoJpegComCachePrivado() throws Exception {
		when(fotoService.foto(7L, USUARIO, false)).thenReturn(Optional.of(BYTES));

		mvc.perform(get("/receitas/7/foto").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().contentType(MediaType.IMAGE_JPEG)).andExpect(content().bytes(BYTES))
				.andExpect(header().string("Cache-Control", containsString("private")));
	}

	@Test
	void miniaturaSaiComoJpeg() throws Exception {
		when(fotoService.miniatura(7L, USUARIO, false)).thenReturn(Optional.of(BYTES));

		mvc.perform(get("/receitas/7/miniatura").with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isOk()).andExpect(content().contentType(MediaType.IMAGE_JPEG))
				.andExpect(content().bytes(BYTES));
	}

	/** Sem foto, receita inexistente ou receita oculta para quem não pode ver: tudo responde 404. */
	@Test
	void semFotoOuSemPermissaoResponde404() throws Exception {
		when(fotoService.foto(eq(7L), any(), eq(false))).thenReturn(Optional.empty());

		mvc.perform(get("/receitas/7/foto").with(user(DadosTeste.usuarioComumLogado())))
				.andExpect(status().isNotFound());
	}

	@Test
	void visitanteNaoVeFoto() throws Exception {
		mvc.perform(get("/receitas/7/foto")).andExpect(redirectedUrl("/login"));
		mvc.perform(get("/receitas/7/miniatura")).andExpect(redirectedUrl("/login"));
	}

	// ------------------------------------------------------------------ na página da receita

	@Test
	void paginaDaReceitaMostraAFotoComAVersaoNoEndereco() throws Exception {
		when(receitaService.detalhar(7L, USUARIO, false)).thenReturn(detalhe(false));
		when(fotoService.versao(7L)).thenReturn(Optional.of(31L));

		mvc.perform(get("/receitas/7").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("/receitas/7/foto?v=31")))
				.andExpect(content().string(not(containsString("Enviar foto"))));
	}

	@Test
	void autorVeOFormularioDeEnvioEOLimiteDeTamanho() throws Exception {
		when(receitaService.detalhar(7L, USUARIO, false)).thenReturn(detalhe(true));
		when(fotoService.versao(7L)).thenReturn(Optional.empty());
		when(fotoService.getTamanhoMaximoMb()).thenReturn(5);

		mvc.perform(get("/receitas/7").with(user(DadosTeste.usuarioComumLogado()))).andExpect(status().isOk())
				.andExpect(content().string(containsString("Adicionar foto")))
				.andExpect(content().string(containsString("com até 5 MB")))
				.andExpect(content().string(not(containsString("Remover foto"))))
				.andExpect(content().string(not(containsString("<img class=\"mc-receita-foto\""))));
	}
}
