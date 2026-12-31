package com.matrixova.auth.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Set;
import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MembershipDto {
    private UUID id;
    private UUID organizationId;
    private String organizationName;
    private String organizationSlug;
    private boolean isOwner;
    private String status;
    private Set<String> roles;
    private Set<String> permissions;
}
