package volvet.meu_cardapio.receita;

import java.util.ArrayList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;

/**
 * Os filtros da tela Explorar. Todos são opcionais; os que forem preenchidos
 * valem juntos ("e"): Massas + Almoço mostra só o que é das duas coisas.
 *
 * O Spring preenche este objeto a partir dos parâmetros do endereço
 * (/explorar?texto=bolo&categoriaId=3). Como a busca é por GET, o endereço
 * guarda a pesquisa: dá para voltar a ela, recarregar ou copiar o link.
 */
@Getter
@Setter
public class FiltroReceitas {

	/** Trecho procurado no título e na descrição. */
	private String texto;

	private Long categoriaId;

	private Long ocasiaoId;

	/** Com várias marcadas, a receita precisa ter todas. */
	private List<Long> caracteristicaIds = new ArrayList<>();

	private Dificuldade dificuldade;

	/** Tempo de preparo máximo, em minutos. */
	private Integer tempoMaximo;

	/** Só as receitas deste autor (usado pela página do autor). */
	private Long autorId;

	/** Verdadeiro quando a pessoa não preencheu nenhum filtro da tela. */
	public boolean isVazio() {
		return (texto == null || texto.isBlank()) && categoriaId == null && ocasiaoId == null
				&& (caracteristicaIds == null || caracteristicaIds.isEmpty()) && dificuldade == null
				&& tempoMaximo == null;
	}
}
