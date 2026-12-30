package com.collabspace.workspace.service;

import com.collabspace.common.exception.ConflictException;
import com.collabspace.common.exception.ForbiddenException;
import com.collabspace.common.exception.ResourceNotFoundException;
import com.collabspace.user.model.User;
import com.collabspace.user.repository.UserRepository;
import com.collabspace.workspace.dto.AddWorkspaceMemberRequest;
import com.collabspace.workspace.dto.CreateWorkspaceRequest;
import com.collabspace.workspace.dto.WorkspaceMemberResponse;
import com.collabspace.workspace.dto.WorkspaceResponse;
import com.collabspace.workspace.model.Workspace;
import com.collabspace.workspace.model.WorkspaceMember;
import com.collabspace.workspace.model.WorkspaceRole;
import com.collabspace.workspace.repository.WorkspaceMemberRepository;
import com.collabspace.workspace.repository.WorkspaceRepository;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class WorkspaceService {

    private final WorkspaceRepository workspaceRepository;
    private final WorkspaceMemberRepository workspaceMemberRepository;
    private final UserRepository userRepository;

    public WorkspaceService(
            WorkspaceRepository workspaceRepository,
            WorkspaceMemberRepository workspaceMemberRepository,
            UserRepository userRepository
    ) {
        this.workspaceRepository = workspaceRepository;
        this.workspaceMemberRepository = workspaceMemberRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public WorkspaceResponse createWorkspace(CreateWorkspaceRequest request, UUID userId) {
        User owner = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String slug = generateUniqueSlug(request.name());
        Workspace workspace = workspaceRepository.save(new Workspace(request.name().trim(), slug, owner));
        workspaceMemberRepository.save(new WorkspaceMember(workspace, owner, WorkspaceRole.OWNER));

        return WorkspaceResponse.from(workspace, WorkspaceRole.OWNER);
    }

    @Transactional(readOnly = true)
    public List<WorkspaceResponse> listUserWorkspaces(UUID userId) {
        return workspaceMemberRepository.findAllByUserId(userId).stream()
                .map(member -> WorkspaceResponse.from(member.getWorkspace(), member.getRole()))
                .toList();
    }

    @Transactional(readOnly = true)
    public WorkspaceResponse getWorkspace(UUID workspaceId, UUID userId) {
        WorkspaceMember member = workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ForbiddenException("You are not a member of this workspace"));
        return WorkspaceResponse.from(member.getWorkspace(), member.getRole());
    }

    @Transactional(readOnly = true)
    public List<WorkspaceMemberResponse> listMembers(UUID workspaceId, UUID userId) {
        requireMembership(workspaceId, userId);
        return workspaceMemberRepository.findAllByWorkspaceId(workspaceId).stream()
                .map(WorkspaceMemberResponse::from)
                .toList();
    }

    @Transactional
    public WorkspaceMemberResponse addMember(UUID workspaceId, AddWorkspaceMemberRequest request, UUID actorId) {
        WorkspaceMember actor = requireMembership(workspaceId, actorId);
        if (actor.getRole() != WorkspaceRole.OWNER && actor.getRole() != WorkspaceRole.ADMIN) {
            throw new ForbiddenException("Only workspace owners or admins can add members");
        }
        if (request.role() == WorkspaceRole.OWNER) {
            throw new IllegalArgumentException("Cannot assign OWNER role when adding a member");
        }

        User target = userRepository.findByEmailIgnoreCase(request.email().trim())
                .orElseThrow(() -> new ResourceNotFoundException("User not found with email: " + request.email()));

        if (workspaceMemberRepository.existsByWorkspaceIdAndUserId(workspaceId, target.getId())) {
            throw new ConflictException("User is already a member of this workspace");
        }

        WorkspaceMember saved = workspaceMemberRepository.save(
                new WorkspaceMember(actor.getWorkspace(), target, request.role())
        );
        return WorkspaceMemberResponse.from(saved);
    }

    public WorkspaceMember requireMembership(UUID workspaceId, UUID userId) {
        if (!workspaceRepository.existsById(workspaceId)) {
            throw new ResourceNotFoundException("Workspace not found");
        }
        return workspaceMemberRepository.findByWorkspaceIdAndUserId(workspaceId, userId)
                .orElseThrow(() -> new ForbiddenException("You are not a member of this workspace"));
    }

    private String generateUniqueSlug(String name) {
        String base = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-|-$", "");
        if (base.isBlank()) {
            base = "workspace";
        }
        String candidate = base;
        if (!workspaceRepository.existsBySlug(candidate)) {
            return candidate;
        }
        return base + "-" + UUID.randomUUID().toString().substring(0, 6);
    }
}
