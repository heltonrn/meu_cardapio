package volvet.meu_cardapio.caracteristica;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Dados que o administrador preenche na tela de característica alimentar (DTO de entrada).
 *
 * A situação (ativo/inativo) não faz parte do formulário: ela é alterada por
 * uma ação própria, na lista.
 */
@Getter
@Setter
public class CaracteristicaAlimentarFormulario {

	@NotBlank(message = "Informe o nome.")
	@Size(max = 60, message = "O nome pode ter no máximo 60 caracteres.")
	private String nome;
}
