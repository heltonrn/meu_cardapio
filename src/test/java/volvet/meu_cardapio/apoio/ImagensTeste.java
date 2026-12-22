package volvet.meu_cardapio.apoio;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;

import javax.imageio.ImageIO;

/**
 * Imagens criadas em memória para os testes, para o repositório não precisar
 * guardar arquivos de foto.
 */
public final class ImagensTeste {

	private ImagensTeste() {
	}

	/** PNG colorido, sem transparência. */
	public static byte[] png(int largura, int altura) {
		return gravar(desenhar(largura, altura, BufferedImage.TYPE_INT_RGB), "png");
	}

	/** PNG com fundo totalmente transparente e um quadrado no canto. */
	public static byte[] pngTransparente(int largura, int altura) {
		BufferedImage imagem = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_ARGB);
		Graphics2D desenho = imagem.createGraphics();
		desenho.setColor(Color.RED);
		desenho.fillRect(0, 0, largura / 4, altura / 4);
		desenho.dispose();
		return gravar(imagem, "png");
	}

	public static byte[] jpeg(int largura, int altura) {
		return gravar(desenhar(largura, altura, BufferedImage.TYPE_INT_RGB), "jpeg");
	}

	/** GIF: uma imagem de verdade, mas de um formato que a aplicação não aceita. */
	public static byte[] gif(int largura, int altura) {
		return gravar(desenhar(largura, altura, BufferedImage.TYPE_INT_RGB), "gif");
	}

	private static BufferedImage desenhar(int largura, int altura, int tipo) {
		BufferedImage imagem = new BufferedImage(largura, altura, tipo);
		Graphics2D desenho = imagem.createGraphics();
		desenho.setColor(new Color(40, 116, 119));
		desenho.fillRect(0, 0, largura, altura);
		desenho.setColor(Color.ORANGE);
		desenho.fillOval(largura / 4, altura / 4, Math.max(1, largura / 2), Math.max(1, altura / 2));
		desenho.dispose();
		return imagem;
	}

	private static byte[] gravar(BufferedImage imagem, String formato) {
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try {
			if (!ImageIO.write(imagem, formato, bytes)) {
				throw new IllegalStateException("O Java não sabe gravar o formato " + formato);
			}
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return bytes.toByteArray();
	}
}
