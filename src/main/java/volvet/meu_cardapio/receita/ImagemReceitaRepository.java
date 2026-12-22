package volvet.meu_cardapio.receita;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/**
 * Acesso às fotos das receitas.
 *
 * As três consultas com @Query buscam só o necessário. "select new ...(coluna)"
 * monta um objeto com uma única coluna, em vez de carregar a entidade inteira
 * (que tem a foto e a miniatura).
 */
public interface ImagemReceitaRepository extends JpaRepository<ImagemReceita, Long> {

	Optional<ImagemReceita> findByReceitaId(Long receitaId);

	/**
	 * O id da foto atual da receita, sem carregar os bytes. Como a troca de foto
	 * cria um registro novo, esse id muda a cada troca e serve de "versão" no
	 * endereço da imagem, para o navegador não mostrar a foto antiga.
	 */
	@Query("select i.id from ImagemReceita i where i.receitaId = :receitaId")
	Optional<Long> buscarVersao(@Param("receitaId") Long receitaId);

	/** Para as listas de cartões: cada linha é um Object[] {id da receita, versão da foto}. */
	@Query("select i.receitaId, i.id from ImagemReceita i where i.receitaId in :ids")
	List<Object[]> buscarVersoesDas(@Param("ids") Collection<Long> ids);

	@Query("select new volvet.meu_cardapio.receita.BytesDaImagem(i.conteudo) "
			+ "from ImagemReceita i where i.receitaId = :receitaId")
	Optional<BytesDaImagem> buscarFoto(@Param("receitaId") Long receitaId);

	@Query("select new volvet.meu_cardapio.receita.BytesDaImagem(i.miniatura) "
			+ "from ImagemReceita i where i.receitaId = :receitaId")
	Optional<BytesDaImagem> buscarMiniatura(@Param("receitaId") Long receitaId);
}
