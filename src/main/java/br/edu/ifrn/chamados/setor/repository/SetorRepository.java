package br.edu.ifrn.chamados.setor.repository;

import br.edu.ifrn.chamados.setor.model.Setor;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface SetorRepository extends JpaRepository<Setor, Long>, JpaSpecificationExecutor<Setor> {
    boolean existsBySiglaIgnoreCaseAndIdNot(String sigla, Long id);
}
