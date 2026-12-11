package com.splitmate.splitmate.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.splitmate.splitmate.entity.Settlement;

public interface SettlementRepository extends JpaRepository<Settlement, Long> {
	List<Settlement> findAllByOrderByCreatedAtDesc();
	List<Settlement> findByGroupMembersUserIdOrderByCreatedAtDesc(Long userId);
	List<Settlement> findByGroupIdOrderByCreatedAtDesc(Long groupId);
}
