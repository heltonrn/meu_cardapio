package volvet.meu_cardapio.usuario;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Usuário da comunidade (tabela usuario, criada na migração V1).
 *
 * O Lombok gera os getters, os setters e o construtor vazio que o JPA exige.
 *
 * Esta classe é uma entidade: representa uma linha do banco. Ela não é usada
 * diretamente nos formulários das telas; para isso existem classes próprias,
 * como CadastroFormulario. Assim, quem preenche um formulário não consegue
 * alterar campos que não deveria (o perfil, por exemplo).
 */
@Entity
@Table(name = "usuario")
@Getter
@Setter
@NoArgsConstructor
public class Usuario {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@Column(nullable = false, length = 120)
	private String nome;

	/** Sempre em minúsculas e sem espaços nas pontas (ver UsuarioService). */
	@Column(nullable = false, length = 254, unique = true)
	private String email;

	/** Hash BCrypt da senha. A senha em si nunca é guardada. */
	@Column(name = "senha_hash", nullable = false, length = 100)
	private String senhaHash;

	/** EnumType.STRING grava o nome (USUARIO), e não a posição (0), no banco. */
	@Enumerated(EnumType.STRING)
	@Column(nullable = false, length = 20)
	private Perfil perfil;

	@Column(nullable = false)
	private boolean ativo;

	@Column(name = "criado_em", nullable = false)
	private LocalDateTime criadoEm;

	@Column(name = "atualizado_em", nullable = false)
	private LocalDateTime atualizadoEm;
}
