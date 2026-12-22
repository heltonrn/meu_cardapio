package volvet.meu_cardapio.config;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Relógio único da aplicação.
 *
 * Toda regra que depende de "agora" (data de publicação de uma receita, prazo
 * de um link de recuperação de senha) deve receber este Clock por injeção e
 * usar LocalDateTime.now(clock), em vez de LocalDateTime.now().
 *
 * Dois motivos:
 * - o fuso fica definido em um só lugar, e não depende do servidor onde a
 * aplicação estiver rodando;
 * - nos testes, o Clock é trocado por um relógio parado, e o resultado deixa
 * de depender da hora em que o teste foi executado.
 */
@Configuration
public class TempoConfig {

	public static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

	@Bean
	Clock clock() {
		return Clock.system(FUSO);
	}
}
