package br.com.pontedobem.repository;

import br.com.pontedobem.entity.DoacaoEfetivada;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface DoacaoEfetivadaRepository extends JpaRepository<DoacaoEfetivada, Long> {

    @EntityGraph(attributePaths = {"item", "doador", "beneficiario", "solicitacao"})
    List<DoacaoEfetivada> findAllByOrderByIdDesc();

    @EntityGraph(attributePaths = {"item", "doador", "beneficiario", "solicitacao"})
    @Query("select d from DoacaoEfetivada d join d.doador p join p.usuario u "
            + "where u.email = :email order by d.id desc")
    List<DoacaoEfetivada> findByDoadorUsuarioEmailOrderByIdDesc(
            @Param("email") String email
    );

    @EntityGraph(attributePaths = {"item", "doador", "beneficiario", "solicitacao"})
    @Query("select d from DoacaoEfetivada d join d.beneficiario b join b.usuario u "
            + "where u.email = :email order by d.id desc")
    List<DoacaoEfetivada> findByBeneficiarioUsuarioEmailOrderByIdDesc(
            @Param("email") String email
    );
}
