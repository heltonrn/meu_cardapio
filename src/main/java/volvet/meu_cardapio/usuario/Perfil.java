package volvet.meu_cardapio.usuario;

/**
 * Perfil de acesso do usuário.
 *
 * O nome de cada valor é gravado no banco (coluna usuario.perfil) e vira a
 * permissão do Spring Security com o prefixo ROLE_ (ex.: ROLE_ADMINISTRADOR).
 * Por isso, não renomeie um valor sem criar uma migração que ajuste os dados.
 */
public enum Perfil {

	/** Pessoa cadastrada pelo formulário público. */
	USUARIO,

	/** Mantém os cadastros de referência e modera a comunidade. */
	ADMINISTRADOR
}
