package volvet.meu_cardapio.receita;

/**
 * Os bytes de uma imagem, e nada mais.
 *
 * Existe para as consultas do ImagemReceitaRepository que buscam só uma das
 * duas colunas de bytes (a foto OU a miniatura), sem carregar a outra.
 */
public class BytesDaImagem {

	private final byte[] bytes;

	public BytesDaImagem(byte[] bytes) {
		this.bytes = bytes;
	}

	public byte[] getBytes() {
		return bytes;
	}
}
