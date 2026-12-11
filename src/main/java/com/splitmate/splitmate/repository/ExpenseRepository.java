package com.splitmate.splitmate.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.splitmate.splitmate.entity.Expense;

public interface ExpenseRepository extends JpaRepository<Expense, Long> {
	List<Expense> findAllByOrderByExpenseDateDescCreatedAtDesc();
	List<Expense> findByGroupIdOrderByExpenseDateDescCreatedAtDesc(Long groupId);
	List<Expense> findByGroupMembersUserIdOrderByExpenseDateDescCreatedAtDesc(Long userId);
	Optional<Expense> findByIdAndGroupMembersUserId(Long id, Long userId);
}
