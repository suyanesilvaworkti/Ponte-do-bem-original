package br.com.pontedobem.repository;

import br.com.pontedobem.entity.Solicitacao;
import br.com.pontedobem.enums.StatusSolicitacao;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SolicitacaoRepository extends JpaRepository<Solicitacao, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select s from Solicitacao s where s.id = :id")
    java.util.Optional<Solicitacao> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"beneficiario", "item"})
    List<Solicitacao> findAllByOrderByIdDesc();

    @Query("select coalesce(sum(s.quantidadeSolicitada), 0L) from Solicitacao s "
            + "where s.item.id = :itemId and s.status = :status")
    Long somarQuantidadePorItemEStatus(
            @Param("itemId") Long itemId,
            @Param("status") StatusSolicitacao status
    );

    @EntityGraph(attributePaths = {"beneficiario", "item"})
    @Query("select s from Solicitacao s join s.beneficiario b join b.usuario u "
            + "where u.email = :email order by s.id desc")
    List<Solicitacao> findByBeneficiarioUsuarioEmailOrderByIdDesc(
            @Param("email") String email
    );

    @EntityGraph(attributePaths = {"beneficiario", "item"})
    @Query("select s from Solicitacao s join s.item i join i.doador d join d.usuario u "
            + "where u.email = :email order by s.id desc")
    List<Solicitacao> findByItemDoadorUsuarioEmailOrderByIdDesc(
            @Param("email") String email
    );
}
