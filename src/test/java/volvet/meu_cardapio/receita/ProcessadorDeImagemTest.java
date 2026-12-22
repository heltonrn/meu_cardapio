package volvet.meu_cardapio.receita;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;

import volvet.meu_cardapio.apoio.ImagensTeste;
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;

/** O que a aplicação aceita como foto e como ela é guardada. Usa imagens criadas em memória. */
class ProcessadorDeImagemTest {

	private final ProcessadorDeImagem processador = new ProcessadorDeImagem();

	private static BufferedImage abrir(byte[] bytes) throws IOException {
		return ImageIO.read(new ByteArrayInputStream(bytes));
	}

	/** Os dois primeiros bytes de todo arquivo JPEG são FF D8. */
	private static boolean ehJpeg(byte[] bytes) {
		return bytes.length > 2 && (bytes[0] & 0xFF) == 0xFF && (bytes[1] & 0xFF) == 0xD8;
	}

	@Test
	void fotoGrandeEReduzidaMantendoAProporcao() throws IOException {
		ImagemProcessada processada = processador.processar(ImagensTeste.jpeg(3200, 2400));

		assertThat(processada.largura()).isEqualTo(1600);
		assertThat(processada.altura()).isEqualTo(1200);
		BufferedImage miniatura = abrir(processada.miniatura());
		assertThat(miniatura.getWidth()).isEqualTo(640);
		assertThat(miniatura.getHeight()).isEqualTo(480);
	}

	@Test
	void fotoEmPeTemAAlturaComoLadoMaior() throws IOException {
		ImagemProcessada processada = processador.processar(ImagensTeste.jpeg(1200, 2400));

		assertThat(processada.largura()).isEqualTo(800);
		assertThat(processada.altura()).isEqualTo(1600);
		assertThat(abrir(processada.miniatura()).getHeight()).isEqualTo(640);
	}

	@Test
	void fotoPequenaNaoEAmpliada() throws IOException {
		ImagemProcessada processada = processador.processar(ImagensTeste.png(300, 200));

		assertThat(processada.largura()).isEqualTo(300);
		assertThat(processada.altura()).isEqualTo(200);
		assertThat(abrir(processada.miniatura()).getWidth()).isEqualTo(300);
	}

	@Test
	void pngEGuardadoComoJpeg() {
		ImagemProcessada processada = processador.processar(ImagensTeste.png(400, 300));

		assertThat(ehJpeg(processada.foto())).isTrue();
		assertThat(ehJpeg(processada.miniatura())).isTrue();
	}

	/** Sem o fundo branco, a área transparente de um PNG viraria preta no JPEG. */
	@Test
	void transparenciaDoPngViraFundoBranco() throws IOException {
		ImagemProcessada processada = processador.processar(ImagensTeste.pngTransparente(400, 400));

		int corDoCantoTransparente = abrir(processada.foto()).getRGB(390, 390);
		int vermelho = (corDoCantoTransparente >> 16) & 0xFF;
		int verde = (corDoCantoTransparente >> 8) & 0xFF;
		int azul = corDoCantoTransparente & 0xFF;
		assertThat(vermelho).isGreaterThan(240);
		assertThat(verde).isGreaterThan(240);
		assertThat(azul).isGreaterThan(240);
	}

	@Test
	void arquivoQueNaoEImagemERecusado() {
		byte[] texto = "isto é um texto, e não uma foto".getBytes(StandardCharsets.UTF_8);

		assertThatThrownBy(() -> processador.processar(texto)).isInstanceOf(RegraDeNegocioException.class)
				.hasMessageContaining("não é uma imagem");
	}

	/** O conteúdo decide: um GIF é uma imagem de verdade, mas não é um formato aceito. */
	@Test
	void formatoDiferenteDeJpegEPngERecusado() {
		assertThatThrownBy(() -> processador.processar(ImagensTeste.gif(100, 100)))
				.isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("JPEG ou PNG");
	}

	@Test
	void imagemCortadaNoMeioERecusadaSemErroInterno() {
		byte[] inteira = ImagensTeste.jpeg(800, 600);
		byte[] cortada = new byte[inteira.length / 3];
		System.arraycopy(inteira, 0, cortada, 0, cortada.length);

		// Dependendo de onde o arquivo foi cortado, o Java lê uma imagem
		// incompleta ou falha; nos dois casos, nunca sai uma exceção que não
		// seja a de regra de negócio.
		try {
			processador.processar(cortada);
		} catch (RegraDeNegocioException esperada) {
			assertThat(esperada.getMessage()).contains("imagem");
		}
	}

	/** 9000 x 10 pixels: arquivo minúsculo, mas com um lado acima do limite. */
	@Test
	void imagemComLadoAcimaDoLimiteERecusadaAntesDeSerAberta() {
		assertThatThrownBy(() -> processador.processar(ImagensTeste.png(9000, 10)))
				.isInstanceOf(RegraDeNegocioException.class).hasMessageContaining("resolução alta demais");
	}
}
