package volvet.meu_cardapio.compartilhado;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class IniciaisTest {

	@ParameterizedTest
	@CsvSource({ "Maria Clara Alves, MA", "rafael costa, RC", "Joana, J", "'  Ana   Souza  ', AS", "élton, É" })
	void usaOPrimeiroEOUltimoNome(String nome, String esperado) {
		assertThat(Iniciais.de(nome)).isEqualTo(esperado);
	}

	@Test
	void nomeVazioOuNuloViraInterrogacao() {
		assertThat(Iniciais.de(null)).isEqualTo("?");
		assertThat(Iniciais.de("   ")).isEqualTo("?");
	}
}
