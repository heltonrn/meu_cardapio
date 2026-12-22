package volvet.meu_cardapio.compartilhado;

/**
 * Limpeza de textos digitados pelo usuário, antes de gravar ou comparar.
 *
 * Classe utilitária: só tem métodos estáticos e não guarda estado. Por isso o
 * construtor é privado (ninguém precisa criar um objeto dela).
 */
public final class TextoNormalizado {

	private TextoNormalizado() {
	}

	/**
	 * Tira os espaços das pontas e troca sequências de espaços por um só.
	 * "  Farinha   de trigo " vira "Farinha de trigo". Nulo vira texto vazio.
	 */
	public static String espacos(String texto) {
		if (texto == null) {
			return "";
		}
		return texto.strip().replaceAll("\\s+", " ");
	}

	/**
	 * Igual a espacos, mas para campos opcionais: se não sobrar nada, devolve
	 * nulo, para o banco guardar "sem valor" em vez de um texto vazio.
	 */
	public static String opcional(String texto) {
		String limpo = espacos(texto);
		return limpo.isEmpty() ? null : limpo;
	}
}
