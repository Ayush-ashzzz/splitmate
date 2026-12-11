package com.splitmate.splitmate.controller;

import java.time.LocalDate;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.splitmate.splitmate.dto.PersonalExpenseDtos.AnalyticsResponse;
import com.splitmate.splitmate.service.PersonalExpenseService;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {
	private final PersonalExpenseService expenses;

	public AnalyticsController(PersonalExpenseService expenses) {
		this.expenses = expenses;
	}

	@GetMapping
	public AnalyticsResponse analytics() { return expenses.analytics(LocalDate.now()); }
}
