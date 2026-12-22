package volvet.meu_cardapio.compartilhado.excecao;

/**
 * Uma regra de negócio não foi atendida (por exemplo: receita sem
 * ingredientes, ingrediente repetido, quantidade sem unidade).
 *
 * É uma recusa esperada, e não uma falha do sistema. A mensagem é escrita
 * para o usuário: o controller a captura e a mostra no topo do formulário.
 */
public class RegraDeNegocioException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public RegraDeNegocioException(String mensagem) {
		super(mensagem);
	}
}
