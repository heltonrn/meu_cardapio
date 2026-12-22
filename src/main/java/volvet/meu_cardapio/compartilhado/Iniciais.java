package volvet.meu_cardapio.compartilhado;

import java.util.Locale;

/**
 * Iniciais de um nome, para o avatar: a primeira letra do primeiro nome e a
 * do último ("Maria Clara Alves" vira "MA"; "Rafael" vira "R").
 */
public final class Iniciais {

	private Iniciais() {
	}

	public static String de(String nome) {
		if (nome == null || nome.isBlank()) {
			return "?";
		}
		String[] partes = nome.strip().split("\\s+");
		String primeira = partes[0].substring(0, 1);
		if (partes.length == 1) {
			return primeira.toUpperCase(Locale.ROOT);
		}
		String ultima = partes[partes.length - 1].substring(0, 1);
		return (primeira + ultima).toUpperCase(Locale.ROOT);
	}
}
