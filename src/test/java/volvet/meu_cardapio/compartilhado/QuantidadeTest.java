package volvet.meu_cardapio.compartilhado;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class QuantidadeTest {

	@ParameterizedTest
	@CsvSource({ "2.000, 2", "0.500, '0,5'", "1.250, '1,25'", "100.000, 100", "0.001, '0,001'" })
	void tiraOsZerosQueSobramEUsaVirgula(String valor, String esperado) {
		assertThat(Quantidade.formatar(new BigDecimal(valor))).isEqualTo(esperado);
	}

	@Test
	void semQuantidadeDevolveTextoVazio() {
		assertThat(Quantidade.formatar(null)).isEmpty();
	}
}
