package com.splitmate.splitmate.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.splitmate.splitmate.dto.BalanceDtos.SettlementRequest;
import com.splitmate.splitmate.dto.BalanceDtos.SettlementResponse;
import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.service.SettlementService;
import com.splitmate.splitmate.service.LocalUserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api")
public class SettlementController {
	private final SettlementService settlementService;
	private final LocalUserService localUser;

	public SettlementController(SettlementService settlementService, LocalUserService localUser) {
		this.settlementService = settlementService;
		this.localUser = localUser;
	}

	@GetMapping("/settlements")
	public List<SettlementResponse> list() {
		return settlementService.list(localUser.current());
	}

	@PostMapping("/groups/{groupId}/settlements")
	@ResponseStatus(HttpStatus.CREATED)
	public SettlementResponse create(@PathVariable Long groupId, @Valid @RequestBody SettlementRequest request) {
		return settlementService.create(groupId, request, localUser.current());
	}

	@PatchMapping("/settlements/{settlementId}/complete")
	public SettlementResponse complete(@PathVariable Long settlementId) {
		return settlementService.complete(settlementId, localUser.current());
	}
}
