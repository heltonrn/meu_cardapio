package volvet.meu_cardapio.unidade;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingTarget;

/**
 * Conversões entre o formulário e a entidade UnidadeMedida. O MapStruct gera a
 * implementação na compilação (ver a explicação em usuario.UsuarioMapper).
 */
@Mapper(componentModel = "spring")
public interface UnidadeMedidaMapper {

	/** Cadastro: cria uma entidade nova a partir do formulário. */
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "ativo", ignore = true)
	@Mapping(target = "criadoEm", ignore = true)
	@Mapping(target = "atualizadoEm", ignore = true)
	UnidadeMedida paraEntidade(UnidadeMedidaFormulario formulario);

	/**
	 * Edição: copia os campos do formulário para uma entidade que já existe.
	 * O @MappingTarget diz ao MapStruct para alterar o objeto recebido, em vez
	 * de criar um novo; assim o id e as datas são preservados.
	 */
	@Mapping(target = "id", ignore = true)
	@Mapping(target = "ativo", ignore = true)
	@Mapping(target = "criadoEm", ignore = true)
	@Mapping(target = "atualizadoEm", ignore = true)
	void atualizar(UnidadeMedidaFormulario formulario, @MappingTarget UnidadeMedida unidadeMedida);

	/** Tela de edição: preenche o formulário com os dados gravados. */
	UnidadeMedidaFormulario paraFormulario(UnidadeMedida unidadeMedida);
}
