package volvet.meu_cardapio.unidade;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Dados que o administrador preenche na tela de unidade de medida (DTO de entrada).
 *
 * A situação (ativo/inativo) não faz parte do formulário: ela é alterada por
 * uma ação própria, na lista.
 */
@Getter
@Setter
public class UnidadeMedidaFormulario {

	@NotBlank(message = "Informe o nome.")
	@Size(max = 40, message = "O nome pode ter no máximo 40 caracteres.")
	private String nome;

	@NotBlank(message = "Informe a abreviação.")
	@Size(max = 10, message = "A abreviação pode ter no máximo 10 caracteres.")
	private String abreviacao;
}
