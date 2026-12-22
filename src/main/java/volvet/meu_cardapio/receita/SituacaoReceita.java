package volvet.meu_cardapio.receita;

/**
 * Situação da receita.
 *
 * PUBLICADA: visível para todos os usuários logados.
 * OCULTA: escondida pela moderação. Só o autor e os administradores a veem.
 *
 * Transições: toda receita nasce PUBLICADA; só um administrador passa de
 * PUBLICADA para OCULTA e de volta. Excluir (ação do autor) apaga a receita,
 * não é uma situação.
 */
public enum SituacaoReceita {

	PUBLICADA("Publicada"), OCULTA("Oculta pela moderação");

	private final String rotulo;

	SituacaoReceita(String rotulo) {
		this.rotulo = rotulo;
	}

	public String getRotulo() {
		return rotulo;
	}
}
