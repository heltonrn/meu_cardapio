package volvet.meu_cardapio.ingrediente;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Dados que o administrador preenche na tela de ingrediente (DTO de entrada).
 *
 * A situação (ativo/inativo) não faz parte do formulário: ela é alterada por
 * uma ação própria, na lista.
 */
@Getter
@Setter
public class IngredienteFormulario {

	@NotBlank(message = "Informe o nome.")
	@Size(max = 120, message = "O nome pode ter no máximo 120 caracteres.")
	private String nome;

	@Size(max = 255, message = "A descrição pode ter no máximo 255 caracteres.")
	private String descricao;
}
