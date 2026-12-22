package volvet.meu_cardapio.feed;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

import volvet.meu_cardapio.compartilhado.web.Paginacao;
import volvet.meu_cardapio.receita.Dificuldade;
import volvet.meu_cardapio.receita.FiltroReceitas;
import volvet.meu_cardapio.receita.ReceitaConsultaService;
import volvet.meu_cardapio.seguranca.UsuarioLogado;

/**
 * Explorar: busca de receitas por texto e por filtros (categoria, ocasião,
 * características alimentares, dificuldade e tempo de preparo).
 *
 * Os filtros chegam pelos parâmetros do endereço e o Spring os coloca em um
 * FiltroReceitas. O BindingResult logo depois dele recolhe os erros de
 * conversão: se alguém editar o endereço e escrever categoriaId=abc, o filtro
 * simplesmente fica vazio, em vez de a tela responder com erro.
 */
@Controller
public class ExplorarController {

	private final ReceitaConsultaService consultaService;

	public ExplorarController(ReceitaConsultaService consultaService) {
		this.consultaService = consultaService;
	}

	@GetMapping("/explorar")
	public String explorar(@ModelAttribute("filtro") FiltroReceitas filtro, BindingResult erros,
			@RequestParam(name = "pagina", required = false) String numeroDaPagina,
			@AuthenticationPrincipal UsuarioLogado usuario, Model model) {
		// O Explorar procura em todas as receitas; o filtro por autor é só da página do autor.
		filtro.setAutorId(null);
		model.addAttribute("pagina", consultaService.buscar(filtro, Paginacao.numero(numeroDaPagina), usuario.getId()));
		model.addAttribute("opcoes", consultaService.opcoesDeFiltro());
		model.addAttribute("dificuldades", Dificuldade.values());
		return "explorar";
	}
}
