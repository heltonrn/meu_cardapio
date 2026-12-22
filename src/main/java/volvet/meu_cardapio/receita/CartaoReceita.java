package volvet.meu_cardapio.receita;

import java.util.List;

import lombok.Builder;
import lombok.Getter;

/**
 * O que um cartão de receita mostra no feed, no Explorar e na página do autor
 * (DTO de saída), com os textos já prontos para exibir.
 */
@Getter
@Builder
public class CartaoReceita {

	private final Long id;
	private final String titulo;
	private final String descricao;
	private final String categoria;
	private final Long autorId;
	private final String autorNome;
	private final String autorIniciais;

	/** "há 18 minutos", "há 2 dias"... */
	private final String publicadaHa;

	private final Integer tempoPreparoMinutos;
	private final String dificuldade;
	private final Integer rendimentoPorcoes;

	/** Características alimentares e ocasiões, nessa ordem. */
	private final List<String> etiquetas;

	/** Versão da foto, para o endereço da miniatura; null se a receita não tiver foto. */
	private final Long fotoVersao;

	/** Quem está vendo é o autor (o cartão mostra o atalho para editar). */
	private final boolean doAutor;
}
