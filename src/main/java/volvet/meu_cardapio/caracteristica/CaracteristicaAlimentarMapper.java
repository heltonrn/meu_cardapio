package volvet.meu_cardapio.caracteristica;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * Conversões entre o formulário e a entidade CaracteristicaAlimentar. O MapStruct gera a
 * implementação na compilação (ver a explicação em usuario.UsuarioMapper).
 */
@Mapper(componentModel = "spring")
public interface CaracteristicaAlimentarMapper {

	/** Cadastro: cria uma entidade nova a partir do formulário. */
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "ativo", ignore = true)
	@Mapping(target = "criadoEm", ignore = true)
	@Mapping(target = "atualizadoEm", ignore = true)
	CaracteristicaAlimentar paraEntidade(CaracteristicaAlimentarFormulario formulario);

	/**
	 * Edição: copia os campos do formulário para uma entidade que já existe.
	 * O @MappingTarget diz ao MapStruct para alterar o objeto recebido, em vez
	 * de criar um novo; assim o id e as datas são preservados.
	 */
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "ativo", ignore = true)
	@Mapping(target = "criadoEm", ignore = true)
	@Mapping(target = "atualizadoEm", ignore = true)
	void atualizar(CaracteristicaAlimentarFormulario formulario, @MappingTarget CaracteristicaAlimentar caracteristicaAlimentar);

	/** Tela de edição: preenche o formulário com os dados gravados. */
	CaracteristicaAlimentarFormulario paraFormulario(CaracteristicaAlimentar caracteristicaAlimentar);
}
