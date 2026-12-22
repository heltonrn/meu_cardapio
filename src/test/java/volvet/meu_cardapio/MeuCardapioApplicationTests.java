package volvet.meu_cardapio;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Sobe a aplicação inteira, com o banco de teste (perfil "teste").
 *
 * O teste não confere nada explicitamente: se alguma configuração estiver
 * errada (bean faltando, migração com erro, entidade diferente da tabela), a
 * aplicação não sobe e o teste falha.
 */
@SpringBootTest
@ActiveProfiles("teste")
class MeuCardapioApplicationTests {

	@Test
	void contextLoads() {
	}

}
