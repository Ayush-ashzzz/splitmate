package com.splitmate.splitmate.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.splitmate.splitmate.dto.ExpenseDtos.CreateExpenseRequest;
import com.splitmate.splitmate.dto.ExpenseDtos.ExpenseResponse;
import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.service.ExpenseService;
import com.splitmate.splitmate.service.LocalUserService;

import jakarta.validation.Valid;

@RestController
public class ExpenseController {
	private final ExpenseService expenseService;
	private final LocalUserService localUser;

	public ExpenseController(ExpenseService expenseService, LocalUserService localUser) {
		this.expenseService = expenseService;
		this.localUser = localUser;
	}

	@PostMapping("/api/groups/{groupId}/expenses")
	@ResponseStatus(HttpStatus.CREATED)
	public ExpenseResponse create(@PathVariable Long groupId, @Valid @RequestBody CreateExpenseRequest request) {
		return expenseService.create(groupId, request, localUser.current());
	}

	@GetMapping("/api/groups/{groupId}/expenses")
	public List<ExpenseResponse> listByGroup(@PathVariable Long groupId) {
		return expenseService.listByGroup(groupId, localUser.current());
	}

	@GetMapping("/api/expenses/{expenseId}")
	public ExpenseResponse get(@PathVariable Long expenseId) {
		return expenseService.get(expenseId, localUser.current());
	}

	@DeleteMapping("/api/expenses/{expenseId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long expenseId) {
		expenseService.delete(expenseId, localUser.current());
	}

}
