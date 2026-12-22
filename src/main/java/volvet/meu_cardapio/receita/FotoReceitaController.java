package volvet.meu_cardapio.receita;

import java.io.IOException;
import java.time.Duration;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;
import volvet.meu_cardapio.seguranca.UsuarioLogado;

/**
 * Envio e exibição da foto da receita.
 *
 * As imagens não são arquivos estáticos: elas saem do banco por estes
 * endereços, que exigem login como todo o resto e respeitam a visibilidade
 * da receita.
 *
 * - GET /receitas/{id}/foto      : a foto da página da receita;
 * - GET /receitas/{id}/miniatura : a versão reduzida, para as listas.
 */
@Controller
@RequestMapping("/receitas/{id}")
public class FotoReceitaController {

	private final FotoReceitaService fotoService;

	public FotoReceitaController(FotoReceitaService fotoService) {
		this.fotoService = fotoService;
	}

	/**
	 * O formulário de envio usa enctype="multipart/form-data", e o arquivo chega
	 * como MultipartFile. O nome do arquivo e o tipo informados pelo navegador
	 * não são usados: quem decide se é uma imagem válida é o conteúdo.
	 */
	@PostMapping("/foto")
	public String enviar(@PathVariable Long id, @RequestParam("arquivo") MultipartFile arquivo,
			@AuthenticationPrincipal UsuarioLogado usuario, RedirectAttributes redirecionamento) throws IOException {
		try {
			fotoService.salvar(id, usuario.getId(), arquivo.getBytes());
			redirecionamento.addFlashAttribute("mensagem", "Foto enviada.");
		} catch (RegraDeNegocioException e) {
			redirecionamento.addFlashAttribute("erro", e.getMessage());
		}
		return "redirect:/receitas/" + id;
	}

	@PostMapping("/foto/remover")
	public String remover(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario,
			RedirectAttributes redirecionamento) {
		fotoService.remover(id, usuario.getId());
		redirecionamento.addFlashAttribute("mensagem", "Foto removida.");
		return "redirect:/receitas/" + id;
	}

	@GetMapping("/foto")
	public ResponseEntity<byte[]> foto(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario) {
		return comoJpeg(fotoService.foto(id, usuario.getId(), usuario.isAdministrador())
				.orElseThrow(() -> new RegistroNaoEncontradoException("Foto não encontrada.")));
	}

	@GetMapping("/miniatura")
	public ResponseEntity<byte[]> miniatura(@PathVariable Long id, @AuthenticationPrincipal UsuarioLogado usuario) {
		return comoJpeg(fotoService.miniatura(id, usuario.getId(), usuario.isAdministrador())
				.orElseThrow(() -> new RegistroNaoEncontradoException("Foto não encontrada.")));
	}

	/**
	 * ResponseEntity permite devolver bytes em vez de uma tela, escolhendo o tipo
	 * do conteúdo e os cabeçalhos.
	 *
	 * Cache "private": só o navegador da própria pessoa pode guardar a imagem
	 * (ela exige login). O endereço usado nas telas leva a versão da foto
	 * (?v=...), então, quando a foto é trocada, o endereço muda e o navegador
	 * busca a nova.
	 */
	private static ResponseEntity<byte[]> comoJpeg(byte[] bytes) {
		return ResponseEntity.ok().contentType(MediaType.IMAGE_JPEG)
				.cacheControl(CacheControl.maxAge(Duration.ofDays(7)).cachePrivate()).body(bytes);
	}
}
