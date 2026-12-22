package volvet.meu_cardapio.ocasiao;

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
 * Ocasião em que a receita costuma ser servida (Almoço, Jantar, Lanche...). Toda receita tem pelo menos uma.
 *
 * Tabela ocasiao, criada na migração V2. É um cadastro de referência,
 * mantido pelo administrador.
 *
 * Um registro em uso nunca é apagado: ele é inativado (ativo = false). Assim,
 * as receitas antigas continuam íntegras e o registro só deixa de aparecer
 * como opção nas receitas novas.
 */
@Entity
@Table(name = "ocasiao")
@Getter
@Setter
@NoArgsConstructor
public class Ocasiao {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	/** Único, sem diferenciar maiúsculas de minúsculas (índice no banco). */
	@Column(nullable = false, length = 60)
	private String nome;

	@Column(nullable = false)
	private Integer ordem;

	@Column(nullable = false)
	private boolean ativo;

	@Column(name = "criado_em", nullable = false)
	private LocalDateTime criadoEm;

	@Column(name = "atualizado_em", nullable = false)
	private LocalDateTime atualizadoEm;
}
