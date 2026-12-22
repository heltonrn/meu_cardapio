package volvet.meu_cardapio.receita;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import volvet.meu_cardapio.compartilhado.excecao.RegistroNaoEncontradoException;
import volvet.meu_cardapio.compartilhado.excecao.RegraDeNegocioException;

/**
 * Regras da foto da receita.
 *
 * - Cada receita tem no máximo uma foto; enviar outra substitui a anterior.
 * - Só o autor envia, troca ou remove a foto.
 * - A foto segue a visibilidade da receita: a de uma receita oculta só é
 * entregue ao autor e aos administradores.
 * - O arquivo tem um tamanho máximo (configurável) e precisa ser uma imagem
 * JPEG ou PNG de verdade (ver ProcessadorDeImagem).
 */
@Service
public class FotoReceitaService {

	private static final int BYTES_POR_MB = 1024 * 1024;

	private final ReceitaRepository receitaRepository;
	private final ImagemReceitaRepository imagemRepository;
	private final ProcessadorDeImagem processador;
	private final Clock clock;
	private final int tamanhoMaximoMb;

	public FotoReceitaService(ReceitaRepository receitaRepository, ImagemReceitaRepository imagemRepository,
			ProcessadorDeImagem processador, Clock clock,
			@Value("${meu-cardapio.foto.tamanho-maximo-mb:5}") int tamanhoMaximoMb) {
		this.receitaRepository = receitaRepository;
		this.imagemRepository = imagemRepository;
		this.processador = processador;
		this.clock = clock;
		this.tamanhoMaximoMb = tamanhoMaximoMb;
	}

	public int getTamanhoMaximoMb() {
		return tamanhoMaximoMb;
	}

	/**
	 * Grava a foto da receita, substituindo a anterior se houver.
	 *
	 * @throws AccessDeniedException   se quem envia não for o autor
	 * @throws RegraDeNegocioException se o arquivo for vazio, grande demais ou
	 *                                 não for uma imagem aceita
	 */
	@Transactional
	public void salvar(Long receitaId, Long usuarioId, byte[] arquivo) {
		conferirAutor(receitaId, usuarioId);
		if (arquivo == null || arquivo.length == 0) {
			throw new RegraDeNegocioException("Escolha um arquivo de imagem.");
		}
		if (arquivo.length > tamanhoMaximoMb * BYTES_POR_MB) {
			throw new RegraDeNegocioException("A foto pode ter no máximo " + tamanhoMaximoMb + " MB.");
		}
		ImagemProcessada processada = processador.processar(arquivo);

		// A foto antiga sai do banco antes de a nova entrar, por causa da
		// restrição "uma foto por receita" (mesmo motivo do flush no ReceitaService).
		imagemRepository.findByReceitaId(receitaId).ifPresent(antiga -> {
			imagemRepository.delete(antiga);
			imagemRepository.flush();
		});

		ImagemReceita imagem = new ImagemReceita();
		imagem.setReceitaId(receitaId);
		imagem.setConteudo(processada.foto());
		imagem.setMiniatura(processada.miniatura());
		imagem.setLargura(processada.largura());
		imagem.setAltura(processada.altura());
		imagem.setTamanhoBytes(processada.foto().length);
		imagem.setCriadoEm(LocalDateTime.now(clock));
		imagemRepository.save(imagem);
	}

	/** @throws AccessDeniedException se quem pede não for o autor */
	@Transactional
	public void remover(Long receitaId, Long usuarioId) {
		conferirAutor(receitaId, usuarioId);
		imagemRepository.findByReceitaId(receitaId).ifPresent(imagemRepository::delete);
	}

	/** O identificador da foto atual, ou vazio se a receita não tiver foto. */
	@Transactional(readOnly = true)
	public Optional<Long> versao(Long receitaId) {
		return imagemRepository.buscarVersao(receitaId);
	}

	/** A foto (JPEG), se existir e se quem pede puder ver a receita. */
	@Transactional(readOnly = true)
	public Optional<byte[]> foto(Long receitaId, Long usuarioId, boolean administrador) {
		if (!podeVer(receitaId, usuarioId, administrador)) {
			return Optional.empty();
		}
		return imagemRepository.buscarFoto(receitaId).map(BytesDaImagem::getBytes);
	}

	/** A miniatura (JPEG), se existir e se quem pede puder ver a receita. */
	@Transactional(readOnly = true)
	public Optional<byte[]> miniatura(Long receitaId, Long usuarioId, boolean administrador) {
		if (!podeVer(receitaId, usuarioId, administrador)) {
			return Optional.empty();
		}
		return imagemRepository.buscarMiniatura(receitaId).map(BytesDaImagem::getBytes);
	}

	private void conferirAutor(Long receitaId, Long usuarioId) {
		Receita receita = receitaRepository.findById(receitaId)
				.orElseThrow(() -> new RegistroNaoEncontradoException("Receita não encontrada."));
		if (!receita.getAutor().getId().equals(usuarioId)) {
			throw new AccessDeniedException("Só o autor pode alterar a foto da receita.");
		}
	}

	private boolean podeVer(Long receitaId, Long usuarioId, boolean administrador) {
		Optional<Receita> receita = receitaRepository.findById(receitaId);
		if (receita.isEmpty()) {
			return false;
		}
		boolean doAutor = receita.get().getAutor().getId().equals(usuarioId);
		return !receita.get().isOculta() || doAutor || administrador;
	}
}
