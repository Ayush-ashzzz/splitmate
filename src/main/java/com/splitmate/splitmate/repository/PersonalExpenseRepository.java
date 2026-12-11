package com.splitmate.splitmate.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.splitmate.splitmate.entity.PersonalExpense;

public interface PersonalExpenseRepository extends JpaRepository<PersonalExpense, Long> {
	List<PersonalExpense> findAllByOrderByExpenseDateDescCreatedAtDesc();
	List<PersonalExpense> findByExpenseDateBetweenOrderByExpenseDateAsc(LocalDate start, LocalDate end);
}
