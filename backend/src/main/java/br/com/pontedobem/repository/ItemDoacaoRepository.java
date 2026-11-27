
package br.com.pontedobem.repository;

import br.com.pontedobem.entity.ItemDoacao;
import br.com.pontedobem.enums.StatusItemDoacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ItemDoacaoRepository extends JpaRepository<ItemDoacao, Long> {

    @EntityGraph(attributePaths = "doador")
    Optional<ItemDoacao> findById(Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select i from ItemDoacao i where i.id = :id")
    Optional<ItemDoacao> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "doador")
    List<ItemDoacao> findByAtivoTrue();

    @EntityGraph(attributePaths = "doador")
    List<ItemDoacao> findByStatus(StatusItemDoacao status);

    @EntityGraph(attributePaths = "doador")
    List<ItemDoacao> findByStatusAndAtivoTrue(StatusItemDoacao status);

    @EntityGraph(attributePaths = "doador")
    List<ItemDoacao> findByDoadorId(Long doadorId);

    @EntityGraph(attributePaths = "doador")
    List<ItemDoacao> findByDoadorIdAndAtivoTrue(Long doadorId);
}
