package volvet.meu_cardapio.receita;

import java.util.ArrayList;
import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Dados que o autor preenche ao publicar ou editar uma receita (DTO de
 * entrada).
 *
 * Os relacionamentos chegam como ids (categoriaId, ocasiaoIds...): quem
 * transforma id em entidade, e confere se ela existe e está ativa, é o
 * ReceitaService.
 *
 * Repare no que NÃO existe aqui: autor, situação e datas. O autor é sempre
 * quem está logado, e a situação só muda pela moderação.
 */
@Getter
@Setter
public class ReceitaFormulario {

	public static final int MAXIMO_DE_INGREDIENTES = 50;

	@NotBlank(message = "Informe o título.")
	@Size(max = 120, message = "O título pode ter no máximo 120 caracteres.")
	private String titulo;

	@Size(max = 500, message = "A descrição pode ter no máximo 500 caracteres.")
	private String descricao;

	@NotBlank(message = "Informe o modo de preparo.")
	@Size(max = 10000, message = "O modo de preparo pode ter no máximo 10.000 caracteres.")
	private String modoPreparo;

	@NotNull(message = "Informe o tempo de preparo.")
	@Min(value = 1, message = "O tempo de preparo deve ser de pelo menos 1 minuto.")
	@Max(value = 1440, message = "O tempo de preparo pode ser de no máximo 1440 minutos (24 horas).")
	private Integer tempoPreparoMinutos;

	@NotNull(message = "Escolha a dificuldade.")
	private Dificuldade dificuldade;

	@NotNull(message = "Informe o rendimento.")
	@Min(value = 1, message = "O rendimento deve ser de pelo menos 1 porção.")
	@Max(value = 500, message = "O rendimento pode ser de no máximo 500 porções.")
	private Integer rendimentoPorcoes;

	@NotNull(message = "Escolha a categoria.")
	private Long categoriaId;

	private List<Long> caracteristicaIds = new ArrayList<>();

	@NotEmpty(message = "Escolha pelo menos uma ocasião.")
	private List<Long> ocasiaoIds = new ArrayList<>();

	/** @Valid faz a validação entrar em cada linha da lista. */
	@Valid
	@Size(max = MAXIMO_DE_INGREDIENTES, message = "A receita pode ter no máximo 50 ingredientes.")
	private List<ItemReceitaFormulario> itens = new ArrayList<>();

	/** Acrescenta linhas em branco à lista de ingredientes. */
	public void acrescentarLinhas(int quantas) {
		for (int i = 0; i < quantas && itens.size() < MAXIMO_DE_INGREDIENTES; i++) {
			itens.add(new ItemReceitaFormulario());
		}
	}
}
