package volvet.meu_cardapio.receita;

import java.math.BigDecimal;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Uma linha da lista de ingredientes no formulário da receita.
 *
 * Aqui ficam só as validações de formato de cada campo. As regras que envolvem
 * mais de um campo ou o banco (quantidade junto com unidade, ingrediente
 * repetido, ingrediente inativo) estão no ReceitaService.
 */
@Getter
@Setter
public class ItemReceitaFormulario {

	private Long ingredienteId;

	@DecimalMin(value = "0.001", message = "A quantidade deve ser maior que zero.")
	@Digits(integer = 6, fraction = 3, message = "A quantidade pode ter até 6 dígitos e 3 casas decimais.")
	private BigDecimal quantidade;

	private Long unidadeMedidaId;

	@Size(max = 120, message = "A observação pode ter no máximo 120 caracteres.")
	private String observacao;

	/**
	 * Linha em que nada foi preenchido. O formulário sempre mostra algumas
	 * linhas em branco a mais; elas são ignoradas.
	 *
	 * O nome não começa com "is" nem "get" de propósito: assim este método não
	 * é confundido com um campo do formulário.
	 */
	public boolean estaVazio() {
		return ingredienteId == null && quantidade == null && unidadeMedidaId == null
				&& (observacao == null || observacao.isBlank());
	}
}
