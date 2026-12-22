package volvet.meu_cardapio.receita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.springframework.security.access.AccessDeniedException;

import volvet.meu_cardapio.apoio.DadosTeste;
import volvet.meu_cardapio.apoio.ImagensTeste;
import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;
import volvet.meu_cardapio.usuario.Perfil;

/**
 * Regras da foto da receita. Repositórios simulados; o processador de imagem é
 * o de verdade. A receita 7 é da usuária 1.
 */
class FotoReceitaServiceTest {

	private static final Clock RELOGIO = Clock.fixed(Instant.parse("2026-12-22T15:00:00Z"),
			ZoneId.of("America/Sao_Paulo"));
	private static final long AUTORA = 1L;
	private static final long OUTRA_PESSOA = 2L;
	private static final int LIMITE_MB = 1;

	private ReceitaRepository receitaRepository;
	private ImagemReceitaRepository imagemRepository;
	private FotoReceitaService service;
	private Receita receita;

	@BeforeEach
	void preparar() {
		receitaRepository = mock(ReceitaRepository.class);
		imagemRepository = mock(ImagemReceitaRepository.class);
		service = new FotoReceitaService(receitaRepository, imagemRepository, new ProcessadorDeImagem(), RELOGIO,
				LIMITE_MB);

		receita = new Receita();
		receita.setId(7L);
		receita.setAutor(DadosTeste.usuario(AUTORA, Perfil.USUARIO));
		receita.setSituacao(SituacaoReceita.PUBLICADA);
		when(receitaRepository.findById(7L)).thenReturn(Optional.of(receita));
		when(imagemRepository.findByReceitaId(7L)).thenReturn(Optional.empty());
		when(imagemRepository.buscarFoto(7L)).thenReturn(Optional.of(new BytesDaImagem(new byte[] { 1, 2, 3 })));
		when(imagemRepository.buscarMiniatura(7L)).thenReturn(Optional.of(new BytesDaImagem(new byte[] { 9 })));
	}

	@Test
	void autoraEnviaAFotoEElaEGravadaProcessada() {
		service.salvar(7L, AUTORA, ImagensTeste.png(2000, 1000));

		ArgumentCaptor<ImagemReceita> gravada = ArgumentCaptor.forClass(ImagemReceita.class);
		verify(imagemRepository).save(gravada.capture());
		ImagemReceita imagem = gravada.getValue();
		assertThat(imagem.getReceitaId()).isEqualTo(7L);
		assertThat(imagem.getLargura()).isEqualTo(1600);
		assertThat(imagem.getAltura()).isEqualTo(800);
		assertThat(imagem.getConteudo()).isNotEmpty();
		assertThat(imagem.getMiniatura()).isNotEmpty();
		assertThat(imagem.getTamanhoBytes()).isEqualTo(imagem.getConteudo().length);
		assertThat(imagem.getCriadoEm()).isNotNull();
	}

	/** "No máximo uma foto por receita": a antiga é apagada antes de a nova ser gravada. */
	@Test
	void enviarOutraFotoSubstituiAAnterior() {
		ImagemReceita antiga = new ImagemReceita();
		antiga.setId(50L);
		when(imagemRepository.findByReceitaId(7L)).thenReturn(Optional.of(antiga));

		service.salvar(7L, AUTORA, ImagensTeste.jpeg(400, 300));

		InOrder ordem = inOrder(imagemRepository);
		ordem.verify(imagemRepository).delete(antiga);
		ordem.verify(imagemRepository).flush();
		ordem.verify(imagemRepository).save(any(ImagemReceita.class));
	}

	@Test
	void outraPessoaNaoEnviaNemRemoveAFoto() {
		assertThatThrownBy(() -> service.salvar(7L, OUTRA_PESSOA, ImagensTeste.png(100, 100)))
				.isInstanceOf(AccessDeniedException.class);
		assertThatThrownBy(() -> service.remover(7L, OUTRA_PESSOA)).isInstanceOf(AccessDeniedException.class);

		verify(imagemRepository, never()).save(any());
		verify(imagemRepository, never()).delete(any());
	}

	@Test
	void arquivoVazioERecusado() {
		assertThatThrownBy(() -> service.salvar(7L, AUTORA, new byte[0])).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("Escolha um arquivo");
	}

	@Test
	void arquivoAcimaDoLimiteERecusadoSemSerAberto() {
		byte[] grandeDemais = new byte[LIMITE_MB * 1024 * 1024 + 1];

		assertThatThrownBy(() -> service.salvar(7L, AUTORA, grandeDemais)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("no máximo 1 MB");
		verify(imagemRepository, never()).save(any());
	}

	@Test
	void arquivoQueNaoEImagemERecusado() {
		assertThatThrownBy(() -> service.salvar(7L, AUTORA, "não sou uma foto".getBytes()))
				.isInstanceOf(RegraDeNegocioException.class);
		verify(imagemRepository, never()).save(any());
	}

	@Test
	void autoraRemoveAFoto() {
		ImagemReceita atual = new ImagemReceita();
		when(imagemRepository.findByReceitaId(7L)).thenReturn(Optional.of(atual));

		service.remover(7L, AUTORA);

		verify(imagemRepository).delete(atual);
	}

	@Test
	void fotoDeReceitaPublicadaEEntregueAQualquerUsuarioLogado() {
		assertThat(service.foto(7L, OUTRA_PESSOA, false).orElseThrow()).containsExactly(1, 2, 3);
		assertThat(service.miniatura(7L, OUTRA_PESSOA, false).orElseThrow()).containsExactly(9);
	}

	@Test
	void fotoDeReceitaOcultaSoVaiParaAAutoraEParaOAdministrador() {
		receita.setSituacao(SituacaoReceita.OCULTA);

		assertThat(service.foto(7L, OUTRA_PESSOA, false)).isEmpty();
		assertThat(service.miniatura(7L, OUTRA_PESSOA, false)).isEmpty();
		assertThat(service.foto(7L, AUTORA, false)).isPresent();
		assertThat(service.foto(7L, OUTRA_PESSOA, true)).isPresent();
	}

	@Test
	void receitaInexistenteNaoTemFotoNemAceitaEnvio() {
		when(receitaRepository.findById(99L)).thenReturn(Optional.empty());

		assertThat(service.foto(99L, AUTORA, false)).isEmpty();
		assertThatThrownBy(() -> service.salvar(99L, AUTORA, ImagensTeste.png(100, 100)))
				.isInstanceOf(RegistroNaoEncontradoException.class);
	}
}
