package volvet.meu_cardapio.ocasiao;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acesso à tabela ocasiao. O Spring Data cria cada consulta a partir do
 * nome do método.
 */
public interface OcasiaoRepository extends JpaRepository<Ocasiao, Long> {

	/** Lista paginada, filtrando por um trecho do nome (trecho vazio = todos). */
	Page<Ocasiao> findByNomeContainingIgnoreCase(String trecho, Pageable paginacao);

	/** Usado no cadastro: já existe alguém com este nome? */
	boolean existsByNomeIgnoreCase(String nome);

	/** Usado na edição: existe OUTRO registro (id diferente) com este nome? */
	boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

	/** Só os ativos, na ordem em que aparecem como opção no formulário de receita. */
	List<Ocasiao> findByAtivoTrueOrderByOrdemAscNomeAsc();
}
