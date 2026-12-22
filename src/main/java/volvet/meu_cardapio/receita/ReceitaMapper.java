package volvet.meu_cardapio.receita;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;
import org.mapstruct.Named;

import volvet.meu_cardapio.caracteristica.CaracteristicaAlimentar;
import volvet.meu_cardapio.ocasiao.Ocasiao;

/**
 * Conversões entre o formulário e a entidade Receita.
 *
 * Aqui o MapStruct mostra recursos além da cópia de campos de mesmo nome:
 * - source = "categoria.id": lê um campo de dentro de outro objeto;
 * - qualifiedByName: usa um método nosso para converter (entidades em ids);
 * - listas: para converter List de ReceitaIngrediente em List de
 * ItemReceitaFormulario, o MapStruct chama sozinho o método paraItem.
 */
@Mapper(componentModel = "spring")
public interface ReceitaMapper {

	/**
	 * Copia para a receita só os campos simples (título, descrição, modo de
	 * preparo, tempo, dificuldade e rendimento). Os relacionamentos são
	 * resolvidos pelo ReceitaService, que precisa consultar o banco e aplicar
	 * as regras; por isso estão todos marcados com ignore.
	 */
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "situacao", ignore = true)
	@Mapping(target = "autor", ignore = true)
	@Mapping(target = "categoria", ignore = true)
	@Mapping(target = "ingredientes", ignore = true)
	@Mapping(target = "caracteristicas", ignore = true)
	@Mapping(target = "ocasioes", ignore = true)
	@Mapping(target = "publicadaEm", ignore = true)
	@Mapping(target = "criadoEm", ignore = true)
	@Mapping(target = "atualizadoEm", ignore = true)
	void copiarCamposSimples(ReceitaFormulario formulario, @MappingTarget Receita receita);

	/** Tela de edição: preenche o formulário com a receita gravada. */
	@Mapping(target = "categoriaId", source = "categoria.id")
	@Mapping(target = "caracteristicaIds", source = "caracteristicas", qualifiedByName = "idsDasCaracteristicas")
	@Mapping(target = "ocasiaoIds", source = "ocasioes", qualifiedByName = "idsDasOcasioes")
	@Mapping(target = "itens", source = "ingredientes")
	ReceitaFormulario paraFormulario(Receita receita);

	@Mapping(target = "ingredienteId", source = "ingrediente.id")
	@Mapping(target = "unidadeMedidaId", source = "unidadeMedida.id")
	ItemReceitaFormulario paraItem(ReceitaIngrediente item);

	@Named("idsDasCaracteristicas")
	default List<Long> idsDasCaracteristicas(Set<CaracteristicaAlimentar> caracteristicas) {
		List<Long> ids = new ArrayList<>();
		for (CaracteristicaAlimentar caracteristica : caracteristicas) {
			ids.add(caracteristica.getId());
		}
		return ids;
	}

	@Named("idsDasOcasioes")
	default List<Long> idsDasOcasioes(Set<Ocasiao> ocasioes) {
		List<Long> ids = new ArrayList<>();
		for (Ocasiao ocasiao : ocasioes) {
			ids.add(ocasiao.getId());
		}
		return ids;
	}
}
