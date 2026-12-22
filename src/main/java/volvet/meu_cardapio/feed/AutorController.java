package volvet.meu_cardapio.feed;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;

import volvet.meu_cardapio.compartilhado.web.Paginacao;
import volvet.meu_cardapio.receita.FiltroReceitas;
import volvet.meu_cardapio.receita.ReceitaConsultaService;
import volvet.meu_cardapio.seguranca.UsuarioLogado;

/**
 * Página de um autor: o nome dele e as receitas que publicou.
 *
 * Mostra só o que é público dentro da comunidade. O e-mail e os outros dados
 * da conta não aparecem (ver PerfilAutor).
 */
@Controller
public class AutorController {

	private final ReceitaConsultaService consultaService;

	public AutorController(ReceitaConsultaService consultaService) {
		this.consultaService = consultaService;
	}

	@GetMapping("/autores/{id}")
	public String receitasDoAutor(@PathVariable Long id,
			@RequestParam(name = "pagina", required = false) String numeroDaPagina,
			@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
		model.addAttribute("autor", consultaService.perfilDoAutor(id));

		FiltroReceitas filtro = new FiltroReceitas();
		filtro.setAutorId(id);
		model.addAttribute("pagina", consultaService.buscar(filtro, Paginacao.numero(numeroDaPagina), usuario.getId()));
		return "autor";
	}
}
