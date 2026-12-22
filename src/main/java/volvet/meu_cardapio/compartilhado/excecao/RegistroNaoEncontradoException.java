package volvet.meu_cardapio.compartilhado.excecao;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Registro que não existe (ou que o usuário não pode ver).
 *
 * Os serviços lançam esta exceção quando procuram algo pelo id e não acham.
 * O @ResponseStatus faz o Spring responder 404 e mostrar a página de erro
 * padrão (error.html), em vez de um erro 500.
 */
@ResponseStatus(HttpStatus.NOT_FOUND)
public class RegistroNaoEncontradoException extends RuntimeException {

	private static final long serialVersionUID = 1L;

	public RegistroNaoEncontradoException(String mensagem) {
		super(mensagem);
	}
}
