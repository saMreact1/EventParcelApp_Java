package com.samreact.eventparcel.domain.repository;

import com.samreact.eventparcel.domain.entity.EventPackage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface EventPackageRepository extends JpaRepository<EventPackage, Long> {
    List<EventPackage> findByGroupId(Long groupId);
    long countByGroupId(Long groupId);
}
