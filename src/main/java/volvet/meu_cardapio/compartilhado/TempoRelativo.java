package volvet.meu_cardapio.compartilhado;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Escreve há quanto tempo algo aconteceu, do jeito que as redes sociais
 * mostram: "agora mesmo", "há 18 minutos", "há 3 horas", "há 2 dias". Depois de
 * 30 dias, mostra a data.
 *
 * O "agora" é recebido por parâmetro (vem do relógio da aplicação), o que
 * permite testar o resultado sem depender da hora em que o teste roda.
 */
public final class TempoRelativo {

	private static final DateTimeFormatter DATA = DateTimeFormatter.ofPattern("dd/MM/yyyy");

	private TempoRelativo() {
	}

	public static String desde(LocalDateTime quando, LocalDateTime agora) {
		Duration passado = Duration.between(quando, agora);
		long minutos = passado.toMinutes();
		if (minutos < 1) {
			return "agora mesmo";
		}
		if (minutos < 60) {
			return "há " + minutos + (minutos == 1 ? " minuto" : " minutos");
		}
		long horas = passado.toHours();
		if (horas < 24) {
			return "há " + horas + (horas == 1 ? " hora" : " horas");
		}
		long dias = passado.toDays();
		if (dias <= 30) {
			return "há " + dias + (dias == 1 ? " dia" : " dias");
		}
		return "em " + quando.format(DATA);
	}
}
