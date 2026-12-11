package com.splitmate.splitmate.controller;

import java.time.LocalDate;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.splitmate.splitmate.dto.TransactionDtos.Page;
import com.splitmate.splitmate.service.TransactionService;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
	private final TransactionService transactions;

	public TransactionController(TransactionService transactions) {
		this.transactions = transactions;
	}

	@GetMapping
	public Page list(@RequestParam(required = false) String type, @RequestParam(required = false) String category,
			@RequestParam(required = false) String q, @RequestParam(required = false) LocalDate startDate,
			@RequestParam(required = false) LocalDate endDate, @RequestParam(defaultValue = "newest") String sort) {
		return transactions.list(type, category, q, startDate, endDate, sort);
	}
}
