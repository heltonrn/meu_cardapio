package volvet.meu_cardapio.usuario;

import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

/**
 * Converte o formulário de cadastro em uma entidade Usuario.
 *
 * Esta interface não tem implementação escrita à mão. Durante a compilação, o
 * MapStruct gera a classe UsuarioMapperImpl (fica em
 * target/generated-sources/annotations), copiando os campos de mesmo nome:
 * aqui, nome e email.
 *
 * componentModel = "spring" faz a classe gerada ser um bean do Spring, que
 * pode ser recebido no construtor de um serviço.
 *
 * Os campos marcados com ignore não vêm do formulário: quem decide o valor
 * deles é o UsuarioService. Declarar cada um aqui é proposital, porque o
 * MapStruct avisa na compilação quando um campo novo da entidade fica sem
 * tratamento.
 */
@Mapper(componentModel = "spring")
public interface UsuarioMapper {

	@Mapping(target = "id", ignore = true)
	@Mapping(target = "senhaHash", ignore = true)
	@Mapping(target = "perfil", ignore = true)
	@Mapping(target = "ativo", ignore = true)
	@Mapping(target = "criadoEm", ignore = true)
	@Mapping(target = "atualizadoEm", ignore = true)
	Usuario paraEntidade(CadastroFormulario formulario);
}
