package com.splitmate.splitmate.dto;

import java.time.Instant;
import java.util.List;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public final class GroupDtos {
	private GroupDtos() { }

	public record GroupRequest(@NotBlank @Size(max = 100) String name, @Size(max = 500) String description) { }
	public record AddMemberRequest(@Size(max = 100) String name, @Email @Size(max = 254) String email) { }
	public record MemberResponse(Long id, String name, String email, String role, Instant joinedAt) { }
	public record GroupResponse(Long id, String name, String description, Instant createdAt,
			MemberResponse createdBy, List<MemberResponse> members) { }
}
