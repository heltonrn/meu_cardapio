package volvet.meu_cardapio.unidade;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Acesso à tabela unidade_medida. O Spring Data cria cada consulta a partir do
 * nome do método.
 */
public interface UnidadeMedidaRepository extends JpaRepository<UnidadeMedida, Long> {

	/** Lista paginada, filtrando por um trecho do nome (trecho vazio = todos). */
	Page<UnidadeMedida> findByNomeContainingIgnoreCase(String trecho, Pageable paginacao);

	/** Usado no cadastro: já existe alguém com este nome? */
	boolean existsByNomeIgnoreCase(String nome);

	/** Usado na edição: existe OUTRO registro (id diferente) com este nome? */
	boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

	/** Só os ativos, na ordem em que aparecem como opção no formulário de receita. */
	List<UnidadeMedida> findByAtivoTrueOrderByNomeAsc();
}
