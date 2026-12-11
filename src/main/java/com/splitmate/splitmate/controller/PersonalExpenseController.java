package com.splitmate.splitmate.controller;

import java.time.LocalDate;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.splitmate.splitmate.dto.PersonalExpenseDtos.ExpenseRequest;
import com.splitmate.splitmate.dto.PersonalExpenseDtos.ExpenseResponse;
import com.splitmate.splitmate.service.PersonalExpenseService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/personal-expenses")
public class PersonalExpenseController {
	private final PersonalExpenseService service;

	public PersonalExpenseController(PersonalExpenseService service) {
		this.service = service;
	}

	@GetMapping
	public List<ExpenseResponse> list(@RequestParam(required = false) String q,
			@RequestParam(required = false) String category, @RequestParam(required = false) LocalDate startDate,
			@RequestParam(required = false) LocalDate endDate, @RequestParam(defaultValue = "newest") String sort) {
		return service.list(q, category, startDate, endDate, sort);
	}

	@GetMapping("/{id}")
	public ExpenseResponse get(@PathVariable Long id) { return service.get(id); }

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public ExpenseResponse create(@Valid @RequestBody ExpenseRequest request) { return service.create(request); }

	@PutMapping("/{id}")
	public ExpenseResponse update(@PathVariable Long id, @Valid @RequestBody ExpenseRequest request) {
		return service.update(id, request);
	}

	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long id) { service.delete(id); }
}
