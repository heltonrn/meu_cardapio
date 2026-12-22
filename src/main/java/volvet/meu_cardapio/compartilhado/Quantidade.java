package volvet.meu_cardapio.compartilhado;

import java.math.BigDecimal;

/**
 * Apresentação de quantidades de ingredientes.
 *
 * No banco a quantidade tem três casas decimais (2.000, 0.500). Na tela, os
 * zeros que sobram somem e o separador decimal é a vírgula: "2" e "0,5".
 */
public final class Quantidade {

	private Quantidade() {
	}

	public static String formatar(BigDecimal quantidade) {
		if (quantidade == null) {
			return "";
		}
		// toPlainString evita a notação científica ("1E+2") que stripTrailingZeros pode produzir.
		return quantidade.stripTrailingZeros().toPlainString().replace('.', ',');
	}
}
