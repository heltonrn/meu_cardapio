package volvet.meu_cardapio.compartilhado.web;

import java.util.function.IntFunction;

import org.springframework.data.domain.Page;

/**
 * Regras comuns da paginação das listas, para todas se comportarem do mesmo
 * jeito.
 *
 * - Cada página mostra no máximo TAMANHO_PAGINA registros.
 * - O número da página vem do endereço como texto: o que não for número (ou
 * for negativo) vira a primeira página, em vez de uma tela de erro.
 * - Página além do fim (endereço editado, ou registros que deixaram de
 * aparecer entre um clique e outro) mostra a última página que existe, em vez
 * de uma lista vazia.
 */
public final class Paginacao {

	/** Quantos registros cada página das listas mostra. */
	public static final int TAMANHO_PAGINA = 10;

	private Paginacao() {
	}

	/** Número da página pedido no endereço (começa em 0). Inválido ou negativo = 0. */
	public static int numero(String pagina) {
		if (pagina == null) {
			return 0;
		}
		try {
			return Math.max(Integer.parseInt(pagina.strip()), 0);
		} catch (NumberFormatException e) {
			return 0;
		}
	}

	/**
	 * Devolve a página como veio ou, se ela passou do fim, busca a última que
	 * existe. Sem nenhum registro, devolve a página vazia como veio.
	 *
	 * @param buscar como buscar outra página, dado o número dela
	 */
	public static <T> Page<T> dentroDoLimite(Page<T> pagina, IntFunction<Page<T>> buscar) {
		if (pagina == null || !pagina.getContent().isEmpty() || pagina.getTotalPages() == 0
				|| pagina.getNumber() < pagina.getTotalPages()) {
			return pagina;
		}
		return buscar.apply(pagina.getTotalPages() - 1);
	}
}
