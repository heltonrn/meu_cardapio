package volvet.meu_cardapio.receita;

/**
 * Dificuldade de preparo. O nome (FACIL) é o que vai para o banco; o rótulo
 * ("Fácil") é o que aparece na tela.
 */
public enum Dificuldade {

	FACIL("Fácil"), MEDIA("Média"), DIFICIL("Difícil");

	private final String rotulo;

	Dificuldade(String rotulo) {
		this.rotulo = rotulo;
	}

	public String getRotulo() {
		return rotulo;
	}
}
