package com.violearamburuu.splitty.controller;

import com.violearamburuu.splitty.DTO.*;
import com.violearamburuu.splitty.model.Group;
import com.violearamburuu.splitty.model.GroupRole;
import com.violearamburuu.splitty.model.User;
import com.violearamburuu.splitty.services.GroupService;
import com.violearamburuu.splitty.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@PreAuthorize("@groupSecurity.isMember(#groupId, authentication.name)")
@RestController
@RequestMapping("/groups")
public class GroupController {

    private final GroupService groupService;
    private final UserService userService;

    public GroupController(GroupService groupService, UserService userService) {
        this.groupService = groupService;
        this.userService = userService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("isAuthenticated()")
    public GroupResponse createGroup(@Valid @RequestBody CreateGroupRequest request, Principal principal) {
        User creator = userService.findUserByEmail(principal.getName());
        Group group = groupService.createGroup(request.name(), request.description(), creator);
        return new GroupResponse(group.getId(), group.getName(), group.getDescription(), GroupRole.OWNER);
    }

    @GetMapping
    @PreAuthorize("isAuthenticated()")
    public List<GroupResponse> getGroups(Principal principal){
        User user = userService.findUserByEmail(principal.getName());
        return groupService.findByUser(user).stream().map(s -> new GroupResponse(s.getGroup().getId(), s.getGroup().getName(), s.getGroup().getDescription(), s.getRole())).toList();
    }

    @GetMapping("/{groupId}")
    public GroupResponse getGroup(@PathVariable long groupId, Principal principal) {
        User user = userService.findUserByEmail(principal.getName());
        Group group = groupService.findGroupById(groupId);
        return new GroupResponse(group.getId(), group.getName(), group.getDescription(), groupService.getUserRole(user, group));
    }

    @PatchMapping("/{groupId}")
    @PreAuthorize("@groupSecurity.isOwner(#groupId, authentication.name)")
    public GroupResponse updateGroup(@Valid @RequestBody UpdateGroupRequest request, @PathVariable long groupId){
        Group group = groupService.updateGroup(groupId, request.name(), request.description());
        return new GroupResponse(group.getId(), group.getName(), group.getDescription(), GroupRole.OWNER);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{groupId}")
    @PreAuthorize("@groupSecurity.isOwner(#groupId, authentication.name)")
    public void deleteGroup(@PathVariable long groupId, Principal principal){
        Group group = groupService.findGroupById(groupId);
        User user = userService.findUserByEmail(principal.getName());
        groupService.deleteGroup(group, user);
    }

    @GetMapping("/{groupId}/members")
    public List<MemberResponse> getMembers(@PathVariable long groupId){
        Group group = groupService.findGroupById(groupId);
        return groupService.findByGroup(group).stream().map(m -> new MemberResponse(m.getUser().getName(), m.getUser().getId(), m.getRole())).toList();
    }

    @PostMapping("/{groupId}/members")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("@groupSecurity.isOwner(#groupId, authentication.name)")
    public MemberResponse addMember(@PathVariable long groupId, @Valid @RequestBody AddMemberRequest request, Principal principal){
        User user = userService.findUserByEmail(principal.getName());
        Group group = groupService.findGroupById(groupId);
        User addedUser = userService.findUserByEmail(request.email());
        groupService.addMemberToGroup(user, addedUser, group);
        return new MemberResponse(addedUser.getName(), addedUser.getId(), GroupRole.MEMBER);
    }

    @ResponseStatus(HttpStatus.NO_CONTENT)
    @DeleteMapping("/{groupId}/members/{userId}")
    public void deleteMember(@PathVariable long groupId, @PathVariable long userId, Principal principal){
        User user = userService.findUserById(userId);
        User currentUser = userService.findUserByEmail(principal.getName());
        Group group = groupService.findGroupById(groupId);
        groupService.removeMemberFromGroup(currentUser, user, group);
    }

    @PutMapping("/{groupId}/owner")
    @PreAuthorize("@groupSecurity.isOwner(#groupId, authentication.name)")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void transferOwnership(@Valid @RequestBody TransferOwnershipRequest request, Principal principal, @PathVariable long groupId){
        User currentOwner = userService.findUserByEmail(principal.getName());
        User newOwner = userService.findUserById(request.userId());
        Group group = groupService.findGroupById(groupId);
        groupService.transferOwnership(group, currentOwner, newOwner);
    }
}
