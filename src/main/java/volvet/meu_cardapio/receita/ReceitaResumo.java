package volvet.meu_cardapio.receita;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * O pouco que uma lista de receitas mostra de cada uma (DTO de saída).
 *
 * As telas não recebem a entidade Receita: recebem este objeto já pronto,
 * montado pelo serviço enquanto a conexão com o banco está aberta. Assim a
 * tela não dispara consultas por conta própria.
 */
@Getter
@AllArgsConstructor
public class ReceitaResumo {

	private final Long id;
	private final String titulo;
	private final String categoria;
	private final String autor;
	private final LocalDateTime publicadaEm;
	private final boolean oculta;

	static ReceitaResumo de(Receita receita) {
		return new ReceitaResumo(receita.getId(), receita.getTitulo(), receita.getCategoria().getNome(),
				receita.getAutor().getNome(), receita.getPublicadaEm(), receita.isOculta());
	}
}
