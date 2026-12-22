package volvet.meu_cardapio.receita;

import java.time.LocalDateTime;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * O que a página de um autor mostra sobre ele. De propósito, só o nome e a
 * data de cadastro: o e-mail e os demais dados da conta nunca aparecem para
 * outros usuários.
 */
@Getter
@AllArgsConstructor
public class PerfilAutor {

	private final Long id;
	private final String nome;
	private final String iniciais;
	private final LocalDateTime membroDesde;
}
