package volvet.meu_cardapio.receita;

import java.time.LocalDateTime;
import java.util.List;

import lombok.Builder;
import lombok.Getter;

/**
 * Tudo o que a tela de detalhe da receita mostra (DTO de saída), já em forma
 * de texto pronto para exibir.
 *
 * @Builder (Lombok) cria o construtor por partes usado no ReceitaService:
 * ReceitaDetalhe.builder().titulo(...).build(). Com muitos campos, fica mais
 * legível do que um construtor com uma dúzia de parâmetros.
 */
@Getter
@Builder
public class ReceitaDetalhe {

	private final Long id;
	private final String titulo;
	private final String descricao;
	private final String modoPreparo;
	private final Integer tempoPreparoMinutos;
	private final String dificuldade;
	private final Integer rendimentoPorcoes;
	private final String categoria;
	private final Long autorId;
	private final String autor;
	private final LocalDateTime publicadaEm;
	private final boolean oculta;
	private final List<String> caracteristicas;
	private final List<String> ocasioes;
	private final List<String> ingredientes;

	/** Quem está vendo é o autor (pode editar e excluir). */
	private final boolean doAutor;

	/** Quem está vendo é administrador (pode ocultar e reexibir). */
	private final boolean paraModerador;
}
