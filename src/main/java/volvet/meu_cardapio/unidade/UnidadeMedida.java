package volvet.meu_cardapio.unidade;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Unidade de medida usada nos ingredientes de uma receita (grama, xícara, colher de sopa...).
 *
 * Tabela unidade_medida, criada na migração V2. É um cadastro de referência,
 * mantido pelo administrador.
 *
 * Um registro em uso nunca é apagado: ele é inativado (ativo = false). Assim,
 * as receitas antigas continuam íntegras e o registro só deixa de aparecer
 * como opção nas receitas novas.
 */
@Entity
@Table(name = "unidade_medida")
@Getter
@Setter
@NoArgsConstructor
public class UnidadeMedida {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Único, sem diferenciar maiúsculas de minúsculas (índice no banco). */
	@Column(nullable = false, length = 40)
	private String nome;

	@Column(nullable = false, length = 10)
	private String abreviacao;

	@Column(nullable = false)
	private boolean ativo;

	@Column(name = "criado_em", nullable = false)
	private LocalDateTime criadoEm;

	@Column(name = "atualizado_em", nullable = false)
	private LocalDateTime atualizadoEm;
}
