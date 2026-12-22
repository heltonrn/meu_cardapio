package volvet.meu_cardapio.usuario;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.Setter;

/**
 * Dados que a pessoa preenche na tela de cadastro (um DTO de entrada).
 *
 * As anotações são do Jakarta Bean Validation: o controller pede a validação
 * com @Valid e, se algo não passar, a tela volta com as mensagens daqui.
 *
 * Repare no que NÃO existe nesta classe: perfil, ativo, id. Como o formulário
 * não tem esses campos, ninguém consegue se cadastrar como administrador
 * mandando um campo a mais na requisição.
 */
@Getter
@Setter
public class CadastroFormulario {

	/** O BCrypt só considera os primeiros 72 bytes da senha; daí o limite. */
	public static final int SENHA_MINIMO = 8;
	public static final int SENHA_MAXIMO = 72;

	@NotBlank(message = "Informe o seu nome.")
	@Size(max = 120, message = "O nome pode ter no máximo 120 caracteres.")
	private String nome;

	@NotBlank(message = "Informe o seu e-mail.")
	@Email(message = "Informe um e-mail válido.")
	@Size(max = 254, message = "O e-mail pode ter no máximo 254 caracteres.")
	private String email;

	@NotBlank(message = "Informe uma senha.")
	@Size(min = SENHA_MINIMO, max = SENHA_MAXIMO, message = "A senha deve ter de 8 a 72 caracteres.")
	private String senha;

	@NotBlank(message = "Repita a senha.")
	private String confirmacaoSenha;

	/**
	 * Validação que envolve dois campos. O Bean Validation trata todo método
	 * "is..." anotado com @AssertTrue como uma regra.
	 *
	 * Quando um dos campos está vazio, devolve true: o aviso de campo
	 * obrigatório já aparece, e não faz sentido mostrar dois erros.
	 */
	@AssertTrue(message = "As duas senhas não são iguais.")
	public boolean isSenhasIguais() {
		if (senha == null || confirmacaoSenha == null) {
			return true;
		}
		return senha.equals(confirmacaoSenha);
	}
}
