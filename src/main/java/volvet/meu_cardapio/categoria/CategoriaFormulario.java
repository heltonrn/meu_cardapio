package volvet.meu_cardapio.categoria;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Dados que o administrador preenche na tela de categoria (DTO de entrada).
 *
 * A situação (ativo/inativo) não faz parte do formulário: ela é alterada por
 * uma ação própria, na lista.
 */
@Getter
@Setter
public class CategoriaFormulario {

	@NotBlank(message = "Informe o nome.")
	@Size(max = 60, message = "O nome pode ter no máximo 60 caracteres.")
	private String nome;

	@Size(max = 16, message = "O ícone pode ter no máximo 16 caracteres.")
	private String icone;
}
