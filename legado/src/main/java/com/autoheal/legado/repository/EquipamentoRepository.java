package com.autoheal.legado.repository;

import com.autoheal.legado.model.Equipamento;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EquipamentoRepository extends JpaRepository<Equipamento, Long> {

    boolean existsByHostnameIgnoreCase(String hostname);

    Page<Equipamento> findAllByOrderByIdDesc(Pageable pageable);
}
