package com.splitmate.splitmate.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.splitmate.splitmate.dto.GroupDtos.AddMemberRequest;
import com.splitmate.splitmate.dto.GroupDtos.GroupRequest;
import com.splitmate.splitmate.dto.GroupDtos.GroupResponse;
import com.splitmate.splitmate.entity.User;
import com.splitmate.splitmate.service.GroupService;
import com.splitmate.splitmate.service.LocalUserService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/groups")
public class GroupController {
	private final GroupService groupService;
	private final LocalUserService localUser;

	public GroupController(GroupService groupService, LocalUserService localUser) {
		this.groupService = groupService;
		this.localUser = localUser;
	}

	@GetMapping
	public List<GroupResponse> list() {
		return groupService.list(localUser.current());
	}

	@PostMapping
	@ResponseStatus(HttpStatus.CREATED)
	public GroupResponse create(@Valid @RequestBody GroupRequest request) {
		return groupService.create(request, localUser.current());
	}

	@GetMapping("/{groupId}")
	public GroupResponse get(@PathVariable Long groupId) {
		return groupService.get(groupId, localUser.current());
	}

	@PatchMapping("/{groupId}")
	public GroupResponse update(@PathVariable Long groupId, @Valid @RequestBody GroupRequest request) {
		return groupService.update(groupId, request, localUser.current());
	}

	@DeleteMapping("/{groupId}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void delete(@PathVariable Long groupId) {
		groupService.delete(groupId, localUser.current());
	}

	@PostMapping("/{groupId}/members")
	public GroupResponse addMember(@PathVariable Long groupId, @Valid @RequestBody AddMemberRequest request) {
		return groupService.addMember(groupId, request, localUser.current());
	}

	@DeleteMapping("/{groupId}/members/me")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void leave(@PathVariable Long groupId) {
		groupService.leave(groupId, localUser.current());
	}
}
