package com.violearamburuu.splitty.controller;


import com.violearamburuu.splitty.model.Group;
import com.violearamburuu.splitty.model.Settlement;
import com.violearamburuu.splitty.model.User;
import com.violearamburuu.splitty.DTO.RecordSettlementRequest;
import com.violearamburuu.splitty.DTO.SettlementResponse;
import com.violearamburuu.splitty.services.GroupService;
import com.violearamburuu.splitty.services.SettlementService;
import com.violearamburuu.splitty.services.UserService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@PreAuthorize("@groupSecurity.isMember(#groupId, authentication.name)")
@RestController
@RequestMapping("/groups/{groupId}/settlements")
public class SettlementController {
    private final SettlementService settlementService;
    private final UserService userService;
    private final GroupService groupService;

    public SettlementController(SettlementService settlementService, UserService userService, GroupService groupService) {
        this.settlementService = settlementService;
        this.userService = userService;
        this.groupService = groupService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SettlementResponse createSettlement(@PathVariable long groupId, @Valid @RequestBody RecordSettlementRequest request, Principal principal) {
        User fromUser = userService.findUserByEmail(principal.getName());
        User toUser = userService.findUserById(request.toUserId());
        Group group = groupService.findGroupById(groupId);

        Settlement settlement = settlementService.recordSettlement(fromUser, toUser, group, request.amount(), request.date());

        return new SettlementResponse(settlement.getId(), fromUser.getId(), fromUser.getName(), toUser.getId(), toUser.getName(), group.getId(), settlement.getAmount(), settlement.getDate());
    }

    @GetMapping
    public List<SettlementResponse> getAll(@PathVariable long groupId){
        Group group = groupService.findGroupById(groupId);
        return settlementService.listSettlementsByGroup(group).stream().map(s -> new SettlementResponse(s.getId(), s.getFromUser().getId(), s.getFromUser().getName(), s.getToUser().getId(), s.getToUser().getName(), s.getGroup().getId(), s.getAmount(), s.getDate())).toList();
    }

    @DeleteMapping("/{settlementId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long groupId, @PathVariable long settlementId, Principal principal){
        User user = userService.findUserByEmail(principal.getName());
        settlementService.delete(groupId, settlementId, user);
    }
}