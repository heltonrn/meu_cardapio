package volvet.meu_cardapio.seguranca;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * "Esqueci minha senha".
 *
 * AINDA NÃO FUNCIONA: por enquanto existe só a tela, com o formulário
 * desabilitado e um aviso. Nenhum e-mail é enviado e nenhuma senha é alterada.
 *
 * Quando a recuperação for implementada, entram aqui o POST que recebe o
 * e-mail e a tela de redefinição aberta pelo link enviado.
 */
@Controller
public class RecuperacaoSenhaController {

	@GetMapping("/esqueci-senha")
	public String exibirTela() {
		return "esqueci-senha";
	}
}
