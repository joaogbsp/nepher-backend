package br.com.nepher.tenant.internal.api;

import java.net.URI;
import java.time.Clock;
import java.util.List;
import java.util.UUID;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import br.com.nepher.identity.UserDirectory;
import br.com.nepher.tenant.TenantAccess;
import br.com.nepher.tenant.TenantMembership;
import br.com.nepher.tenant.internal.api.dto.CreateInvitationRequest;
import br.com.nepher.tenant.internal.api.dto.CreatedInvitationResponse;
import br.com.nepher.tenant.internal.api.dto.DeactivateMemberRequest;
import br.com.nepher.tenant.internal.api.dto.InvitationResponse;
import br.com.nepher.tenant.internal.api.dto.MemberResponse;
import br.com.nepher.tenant.internal.api.dto.UpdatePermissionsRequest;
import br.com.nepher.tenant.internal.api.dto.UpdateRolesRequest;
import br.com.nepher.tenant.internal.application.InvitationService;
import br.com.nepher.tenant.internal.application.TeamService;
import br.com.nepher.tenant.internal.domain.Member;

/**
 * Equipe e convites. Gestão é exclusiva do administrador do estabelecimento; o profissional só consulta
 * o próprio vínculo ({@code /members/me}) e não vê os demais membros.
 */
@RestController
@RequestMapping("/api/v1/tenants/{tenantId}")
@Tag(name = "Equipe")
class TeamController {

    private final TenantAccess access;
    private final TeamService team;
    private final InvitationService invitations;
    private final UserDirectory users;
    private final Clock clock;

    TeamController(TenantAccess access, TeamService team, InvitationService invitations, UserDirectory users,
            Clock clock) {
        this.access = access;
        this.team = team;
        this.invitations = invitations;
        this.users = users;
        this.clock = clock;
    }

    @GetMapping("/members")
    @Operation(summary = "Lista a equipe (administrador)")
    List<MemberResponse> members(@PathVariable UUID tenantId) {
        access.requireAdmin(tenantId);
        List<Member> members = team.list(tenantId);
        var summaries = users.findSummaries(members.stream().map(Member::getUserId).toList());
        return members.stream().map(m -> MemberResponse.from(m, summaries.get(m.getUserId()))).toList();
    }

    @GetMapping("/members/me")
    @Operation(summary = "O próprio vínculo: papéis e permissões")
    MemberResponse me(@PathVariable UUID tenantId) {
        TenantMembership membership = access.requireMember(tenantId);
        Member member = team.get(tenantId, membership.memberId());
        return MemberResponse.from(member, users.findSummaries(List.of(member.getUserId())).get(member.getUserId()));
    }

    @PutMapping("/members/{memberId}/permissions")
    @Operation(summary = "Define as permissões granulares de um membro (administrador)")
    MemberResponse replacePermissions(@PathVariable UUID tenantId, @PathVariable UUID memberId,
            @Valid @RequestBody UpdatePermissionsRequest request) {
        TenantMembership admin = access.requireAdmin(tenantId);
        return withUser(team.replacePermissions(tenantId, memberId, request.permissions(), admin.userId()));
    }

    @PutMapping("/members/{memberId}/roles")
    @Operation(summary = "Define os papéis de um membro (administrador); o último administrador não pode ser removido")
    MemberResponse replaceRoles(@PathVariable UUID tenantId, @PathVariable UUID memberId,
            @Valid @RequestBody UpdateRolesRequest request) {
        TenantMembership admin = access.requireAdmin(tenantId);
        return withUser(team.replaceRoles(tenantId, memberId, request.roles(), admin.userId()));
    }

    @PostMapping("/members/{memberId}/deactivate")
    @Operation(summary = "Desliga um membro; o acesso cai imediatamente (administrador)")
    MemberResponse deactivate(@PathVariable UUID tenantId, @PathVariable UUID memberId,
            @Valid @RequestBody(required = false) DeactivateMemberRequest request) {
        TenantMembership admin = access.requireAdmin(tenantId);
        String reason = request == null ? null : request.reason();
        return withUser(team.deactivate(tenantId, memberId, reason, admin.userId()));
    }

    @PostMapping("/invitations")
    @Operation(summary = "Cria convite (administrador). O token aparece só nesta resposta")
    ResponseEntity<CreatedInvitationResponse> invite(@PathVariable UUID tenantId,
            @Valid @RequestBody CreateInvitationRequest request) {
        TenantMembership admin = access.requireAdmin(tenantId);
        var issued = invitations.create(tenantId, request.role(), request.email(), admin.userId());
        var invitation = issued.invitation();
        return ResponseEntity
                .created(URI.create("/api/v1/tenants/" + tenantId + "/invitations/" + invitation.getId()))
                .body(new CreatedInvitationResponse(invitation.getId(), invitation.getRole(), invitation.getEmail(),
                        invitation.getExpiresAt(), issued.rawToken()));
    }

    @GetMapping("/invitations")
    @Operation(summary = "Últimos convites do estabelecimento (administrador)")
    List<InvitationResponse> listInvitations(@PathVariable UUID tenantId) {
        access.requireAdmin(tenantId);
        var now = clock.instant();
        return invitations.list(tenantId).stream().map(i -> InvitationResponse.from(i, now)).toList();
    }

    @PostMapping("/invitations/{invitationId}/revoke")
    @Operation(summary = "Revoga convite pendente (administrador)")
    InvitationResponse revoke(@PathVariable UUID tenantId, @PathVariable UUID invitationId) {
        TenantMembership admin = access.requireAdmin(tenantId);
        return InvitationResponse.from(invitations.revoke(tenantId, invitationId, admin.userId()), clock.instant());
    }

    private MemberResponse withUser(Member member) {
        var summary = users.findSummaries(List.of(member.getUserId())).get(member.getUserId());
        return MemberResponse.from(member, summary);
    }
}
