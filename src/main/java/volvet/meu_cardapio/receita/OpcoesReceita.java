package volvet.meu_cardapio.receita;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentar;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.ingrediente.Ingrediente;
import volvet.meu_cardapio.ocasiao.Ocasiao;
import volvet.meu_cardapio.unidade.UnidadeMedida;

/**
 * As opções que o formulário de receita oferece em cada lista de escolha.
 *
 * Em uma receita nova, só entram registros ativos. Na edição, entram também
 * os que a receita já usa, mesmo que tenham sido inativados depois: inativar
 * um ingrediente não pode estragar as receitas que já o tinham.
 */
@Getter
@AllArgsConstructor
public class OpcoesReceita {

	private final List<Categoria> categorias;
	private final List<CaracteristicaAlimentar> caracteristicas;
	private final List<Ocasiao> ocasioes;
	private final List<Ingrediente> ingredientes;
	private final List<UnidadeMedida> unidades;
}
