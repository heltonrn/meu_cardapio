package volvet.meu_cardapio.usuario;

/**
 * Já existe um usuário com o e-mail informado.
 *
 * É uma recusa esperada (regra de negócio), e não uma falha do sistema: o
 * controller a captura e mostra a mensagem ao lado do campo de e-mail.
 */
public class EmailEmUsoException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public EmailEmUsoException() {
		super("Já existe uma conta com este e-mail.");
	}
}
