package volvet.meu_cardapio.receita;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Locale;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;

import org.springframework.stereotype.Component;

import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;

/**
 * Confere e prepara a foto enviada pelo usuário. Usa só o que já vem no Java
 * (pacote javax.imageio), sem biblioteca extra.
 *
 * Um arquivo enviado por um usuário nunca é confiável. Por isso:
 *
 * 1. O formato é descoberto pelo CONTEÚDO do arquivo, e não pelo nome nem pelo
 * tipo informado pelo navegador (os dois podem ser falsificados). Só JPEG e
 * PNG são aceitos.
 *
 * 2. As dimensões são lidas do cabeçalho ANTES de decodificar a imagem, e há um
 * limite de pixels. Um arquivo pequeno pode declarar uma imagem gigantesca e
 * esgotar a memória do servidor ao ser aberto ("bomba de descompressão").
 *
 * 3. O arquivo original nunca é gravado. A imagem é redesenhada e salva de
 * novo como JPEG. Com isso somem os dados escondidos no arquivo (como a
 * localização GPS que os celulares gravam na foto) e qualquer conteúdo
 * estranho embutido nele.
 *
 * Limitação conhecida: a orientação gravada pelo celular nos dados da foto
 * (EXIF) não é lida, então uma foto tirada com o aparelho na vertical pode
 * aparecer deitada.
 */
@Component
public class ProcessadorDeImagem {

	/** Maior largura ou altura aceita no arquivo enviado, em pixels. */
	static final int LADO_MAXIMO_ACEITO = 8000;

	/**
	 * Maior número de pixels aceito (25 milhões, ou 25 megapixels). Aberta na
	 * memória, uma imagem ocupa cerca de 4 bytes por pixel: 25 megapixels são
	 * uns 100 MB, não importa o tamanho do arquivo.
	 */
	static final long PIXELS_MAXIMOS_ACEITOS = 25_000_000L;

	/** Maior lado da foto gravada para a página da receita. */
	static final int LADO_MAXIMO_DA_FOTO = 1600;

	/** Maior lado da miniatura gravada para as listas. */
	static final int LADO_MAXIMO_DA_MINIATURA = 640;

	/** Qualidade do JPEG, de 0 a 1. 0,85 é um bom equilíbrio entre tamanho e aparência. */
	private static final float QUALIDADE_JPEG = 0.85f;

	/**
	 * @throws RegraDeNegocioException se o arquivo não for uma imagem JPEG ou
	 *                                 PNG válida, ou se for grande demais
	 */
	public ImagemProcessada processar(byte[] arquivo) {
		BufferedImage original = ler(arquivo);
		BufferedImage foto = redesenhar(original, LADO_MAXIMO_DA_FOTO);
		BufferedImage miniatura = redesenhar(original, LADO_MAXIMO_DA_MINIATURA);
		return new ImagemProcessada(paraJpeg(foto), paraJpeg(miniatura), foto.getWidth(), foto.getHeight());
	}

	private static BufferedImage ler(byte[] arquivo) {
		try (ImageInputStream entrada = ImageIO.createImageInputStream(new ByteArrayInputStream(arquivo))) {
			// O ImageIO examina os primeiros bytes e devolve o leitor do formato encontrado.
			Iterator<ImageReader> leitores = ImageIO.getImageReaders(entrada);
			if (!leitores.hasNext()) {
				throw new RegraDeNegocioException("O arquivo enviado não é uma imagem. Envie uma foto JPEG ou PNG.");
			}
			ImageReader leitor = leitores.next();
			try {
				String formato = leitor.getFormatName().toLowerCase(Locale.ROOT);
				if (!formato.equals("jpeg") && !formato.equals("png")) {
					throw new RegraDeNegocioException("Formato de imagem não aceito. Envie uma foto JPEG ou PNG.");
				}

				leitor.setInput(entrada);
				int largura = leitor.getWidth(0);
				int altura = leitor.getHeight(0);
				if (largura > LADO_MAXIMO_ACEITO || altura > LADO_MAXIMO_ACEITO
						|| (long) largura * altura > PIXELS_MAXIMOS_ACEITOS) {
					throw new RegraDeNegocioException("A imagem tem resolução alta demais (o máximo é 25 megapixels). "
							+ "Reduza a foto e envie de novo.");
				}
				return leitor.read(0);
			} finally {
				leitor.dispose();
			}
		} catch (IOException | RuntimeException e) {
			if (e instanceof RegraDeNegocioException regra) {
				throw regra;
			}
			// Arquivo corrompido ou com uma variação do formato que o Java não lê.
			throw new RegraDeNegocioException("Não foi possível ler a imagem. Tente outra foto, em JPEG ou PNG.");
		}
	}

	/**
	 * Desenha a imagem em uma nova, com fundo branco e, se preciso, menor, sem
	 * mudar a proporção. O fundo branco é necessário porque o JPEG não tem
	 * transparência: sem ele, as áreas transparentes de um PNG ficariam pretas.
	 */
	private static BufferedImage redesenhar(BufferedImage original, int ladoMaximo) {
		int largura = original.getWidth();
		int altura = original.getHeight();
		int maiorLado = Math.max(largura, altura);
		if (maiorLado > ladoMaximo) {
			double escala = (double) ladoMaximo / maiorLado;
			largura = Math.max(1, (int) Math.round(largura * escala));
			altura = Math.max(1, (int) Math.round(altura * escala));
		}

		BufferedImage nova = new BufferedImage(largura, altura, BufferedImage.TYPE_INT_RGB);
		Graphics2D desenho = nova.createGraphics();
		try {
			desenho.setColor(Color.WHITE);
			desenho.fillRect(0, 0, largura, altura);
			desenho.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
			desenho.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
			desenho.drawImage(original, 0, 0, largura, altura, null);
		} finally {
			desenho.dispose();
		}
		return nova;
	}

	private static byte[] paraJpeg(BufferedImage imagem) {
		ImageWriter escritor = ImageIO.getImageWritersByFormatName("jpeg").next();
		ImageWriteParam parametros = escritor.getDefaultWriteParam();
		parametros.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
		parametros.setCompressionQuality(QUALIDADE_JPEG);

		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ImageOutputStream saida = ImageIO.createImageOutputStream(bytes)) {
			escritor.setOutput(saida);
			escritor.write(null, new IIOImage(imagem, null, null), parametros);
		} catch (IOException e) {
			throw new IllegalStateException("Falha ao gravar a imagem em JPEG", e);
		} finally {
			escritor.dispose();
		}
		// Só depois de fechar a saída (fim do try) todos os bytes estão no array.
		return bytes.toByteArray();
	}
}
