package volvet.meu_cardapio.ocasiao;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Dados que o administrador preenche na tela de ocasião (DTO de entrada).
 *
 * A situação (ativo/inativo) não faz parte do formulário: ela é alterada por
 * uma ação própria, na lista.
 */
@Getter
@Setter
public class OcasiaoFormulario {

	@NotBlank(message = "Informe o nome.")
	@Size(max = 60, message = "O nome pode ter no máximo 60 caracteres.")
	private String nome;

	@NotNull(message = "Informe a ordem de exibição.")
	@Min(value = 0, message = "A ordem não pode ser negativa.")
	@Max(value = 9999, message = "A ordem pode ser no máximo 9999.")
	private Integer ordem;
}
