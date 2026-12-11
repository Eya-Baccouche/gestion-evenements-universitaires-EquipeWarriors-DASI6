package com.warriors.planning.repositories;

import com.warriors.planning.entities.TableSalle;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TableSalleRepository extends JpaRepository<TableSalle, Long> {

    List<TableSalle> findBySalleId(Long salleId);

    boolean existsByNumeroIgnoreCaseAndSalleId(String numero, Long salleId);

    boolean existsByNumeroIgnoreCaseAndSalleIdAndIdNot(String numero, Long salleId, Long id);
}
