package volvet.meu_cardapio.feed;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import volvet.meu_cardapio.compartilhado.web.Paginacao;
import volvet.meu_cardapio.receita.FiltroReceitas;
import volvet.meu_cardapio.receita.ReceitaConsultaService;
import volvet.meu_cardapio.seguranca.UsuarioLogado;

/**
 * Tela inicial da comunidade (feed), para onde o usuário vai depois do login:
 * as receitas publicadas por todos, da mais recente para a mais antiga.
 *
 * O feed é a mesma consulta do Explorar, sem nenhum filtro.
 */
@Controller
public class FeedController {

	private final ReceitaConsultaService consultaService;

	public FeedController(ReceitaConsultaService consultaService) {
		this.consultaService = consultaService;
	}

	@GetMapping("/")
	public String feed(@RequestParam(name = "pagina", required = false) String numeroDaPagina,
			@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
		model.addAttribute("pagina",
				consultaService.buscar(new FiltroReceitas(), Paginacao.numero(numeroDaPagina), usuario.getId()));
		model.addAttribute("categorias", consultaService.opcoesDeFiltro().getCategorias());
		return "feed";
	}
}
