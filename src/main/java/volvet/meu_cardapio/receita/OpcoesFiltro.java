package volvet.meu_cardapio.receita;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Getter;
import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentar;
import volvet.meu_cardapio.categoria.Categoria;
import volvet.meu_cardapio.ocasiao.Ocasiao;

/** As opções (só registros ativos) das listas de filtro do Explorar e do feed. */
@Getter
@AllArgsConstructor
public class OpcoesFiltro {

	private final List<Categoria> categorias;
	private final List<Ocasiao> ocasioes;
	private final List<CaracteristicaAlimentar> caracteristicas;
}
