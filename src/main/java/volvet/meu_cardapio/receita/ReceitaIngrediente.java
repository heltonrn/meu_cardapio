package volvet.meu_cardapio.receita;

import java.math.BigDecimal;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import volvet.meu_cardapio.compartilhado.Quantidade;
import volvet.meu_cardapio.ingrediente.Ingrediente;
import volvet.meu_cardapio.unidade.UnidadeMedida;

/**
 * Um item da lista de ingredientes de uma receita: qual ingrediente, quanto e
 * em que posição da lista.
 *
 * Quantidade e unidade andam juntas. As duas vazias significam "a gosto".
 */
@Entity
@Table(name = "receita_ingrediente")
@Getter
@Setter
@NoArgsConstructor
public class ReceitaIngrediente {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "receita_id", nullable = false)
	private Receita receita;

	@ManyToOne(fetch = FetchType.LAZY, optional = false)
	@JoinColumn(name = "ingrediente_id", nullable = false)
	private Ingrediente ingrediente;

	@ManyToOne(fetch = FetchType.LAZY)
	@JoinColumn(name = "unidade_medida_id")
	private UnidadeMedida unidadeMedida;

	/** BigDecimal, e não double: valores decimais exatos (0.1 + 0.2 = 0.3). */
	@Column(precision = 9, scale = 3)
	private BigDecimal quantidade;

	@Column(length = 120)
	private String observacao;

	/** Posição na lista (0, 1, 2...). */
	@Column(nullable = false)
	private int ordem;

	/**
	 * O item escrito como aparece na receita:
	 * "2 xíc. de Farinha de trigo (peneirada)" ou "Sal a gosto".
	 */
	public String descrever() {
		StringBuilder texto = new StringBuilder();
		if (quantidade == null) {
			texto.append(ingrediente.getNome()).append(" a gosto");
		} else {
			texto.append(Quantidade.formatar(quantidade)).append(' ').append(unidadeMedida.getAbreviacao())
					.append(" de ").append(ingrediente.getNome());
		}
		if (observacao != null && !observacao.isBlank()) {
			texto.append(" (").append(observacao).append(')');
		}
		return texto.toString();
	}
}
