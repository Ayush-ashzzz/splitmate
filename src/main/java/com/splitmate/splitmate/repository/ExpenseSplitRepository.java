package com.splitmate.splitmate.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.splitmate.splitmate.entity.ExpenseSplit;

public interface ExpenseSplitRepository extends JpaRepository<ExpenseSplit, Long> {
	List<ExpenseSplit> findByExpenseIdOrderByUserIdAsc(Long expenseId);
	List<ExpenseSplit> findByExpenseGroupId(Long groupId);
	List<ExpenseSplit> findByUserId(Long userId);
}
