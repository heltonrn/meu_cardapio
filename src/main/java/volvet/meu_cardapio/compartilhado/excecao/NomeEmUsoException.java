package volvet.meu_cardapio.compartilhado.excecao;

/**
 * Já existe um registro com o nome informado (cadastros de referência:
 * categorias, ingredientes etc.).
 *
 * É uma recusa esperada (regra de negócio): o controller a captura e mostra a
 * mensagem ao lado do campo "nome".
 */
public class NomeEmUsoException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public NomeEmUsoException(String mensagem) {
		super(mensagem);
	}
}
