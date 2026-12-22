package volvet.meu_cardapio.receita;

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
 * A foto de uma receita (tabela imagem_receita, migração V5).
 *
 * Esta entidade não aparece dentro da Receita, e a ligação é só o campo
 * receitaId. É de propósito: se a Receita tivesse um campo com a imagem,
 * qualquer consulta de receitas correria o risco de trazer os bytes junto.
 * Quem precisa da foto pede por aqui, pelo id da receita.
 *
 * byte[] sem @Lob: no PostgreSQL isso vira BYTEA. Com @Lob viraria um "large
 * object" (tipo OID), que é mais trabalhoso de usar.
 */
@Entity
@Table(name = "imagem_receita")
@Getter
@Setter
@NoArgsConstructor
public class ImagemReceita {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(name = "receita_id", nullable = false, unique = true)
	private Long receitaId;

	/** A foto para a página da receita, já redimensionada (JPEG). */
	@Column(nullable = false)
	private byte[] conteudo;

	/** Versão reduzida para as listas (JPEG). */
	@Column(nullable = false)
	private byte[] miniatura;

	@Column(nullable = false)
	private int largura;

	@Column(nullable = false)
	private int altura;

	@Column(name = "tamanho_bytes", nullable = false)
	private int tamanhoBytes;

	@Column(name = "criado_em", nullable = false)
	private LocalDateTime criadoEm;
}
