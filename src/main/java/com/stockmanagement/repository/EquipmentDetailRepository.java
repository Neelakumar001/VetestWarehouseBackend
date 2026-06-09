package com.stockmanagement.repository;

import com.stockmanagement.entity.EquipmentDetail;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface EquipmentDetailRepository extends JpaRepository<EquipmentDetail, Long> {
    List<EquipmentDetail> findByParentIdAndParentType(Long parentId, String parentType);
}
