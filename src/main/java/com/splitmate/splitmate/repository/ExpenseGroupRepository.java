package com.splitmate.splitmate.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.splitmate.splitmate.entity.ExpenseGroup;

public interface ExpenseGroupRepository extends JpaRepository<ExpenseGroup, Long> {
	List<ExpenseGroup> findAllByOrderByCreatedAtDesc();
	List<ExpenseGroup> findDistinctByMembersUserIdOrderByCreatedAtDesc(Long userId);
	Optional<ExpenseGroup> findByIdAndMembersUserId(Long id, Long userId);
}
