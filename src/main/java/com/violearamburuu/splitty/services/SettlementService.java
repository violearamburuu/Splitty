package com.violearamburuu.splitty.services;

import com.violearamburuu.splitty.exception.BadRequestException;
import com.violearamburuu.splitty.exception.ForbiddenException;
import com.violearamburuu.splitty.exception.NotFoundException;
import com.violearamburuu.splitty.model.*;
import com.violearamburuu.splitty.repository.GroupMembershipRepository;
import com.violearamburuu.splitty.repository.GroupRepository;
import com.violearamburuu.splitty.repository.SettlementRepository;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
public class SettlementService {
    private final SettlementRepository settlementRepository;
    private final GroupRepository groupRepository;
    private final GroupService groupService;
    private final GroupMembershipRepository groupMembershipRepository;

    public SettlementService(SettlementRepository settlementRepository, GroupRepository groupRepository, GroupService groupService, GroupMembershipRepository groupMembershipRepository) {
        this.settlementRepository = settlementRepository;
        this.groupRepository = groupRepository;
        this.groupService = groupService;
        this.groupMembershipRepository = groupMembershipRepository;
    }

    public Settlement recordSettlement(User fromUser, User toUser, Group group, BigDecimal amount, LocalDate date){
        groupRepository.findById(group.getId()).orElseThrow(() -> new NotFoundException("This group does not exist."));
        List<User> members = groupService.getAllGroupMembers(group);
        if(!members.contains(fromUser) || !members.contains(toUser)) throw new BadRequestException("These users do not belong to this group.");
        if (toUser.getEmail().equals(fromUser.getEmail())) throw new BadRequestException("You cannot settle with yourself.");
        if(amount.compareTo(BigDecimal.ZERO) <= 0) throw new BadRequestException("Amount cannot be less or equal to zero.");

        Settlement settlement = new Settlement(fromUser, toUser, group, amount, date);
        settlementRepository.save(settlement);
        return settlement;
    }

    public List<Settlement> listSettlementsByUser(User user){
        List<Settlement> settlements = settlementRepository.findAllByFromUser(user);
        settlements.addAll(settlementRepository.findAllByToUser(user));
        return settlements;
    }

    public List<Settlement> listSettlementsByGroup(Group group){
        List<Settlement> settlements = settlementRepository.findAllByGroup(group);
        return settlements;
    }

    public void delete(long groupId, long settlementId, User user){
        Settlement settlement = settlementRepository.findByIdAndGroupId(settlementId, groupId).orElseThrow(() -> new NotFoundException("This settlement does not exist."));
        boolean isPayer = settlement.getFromUser().getId() == user.getId();
        boolean isOwner = groupMembershipRepository.existsByUserEmailAndGroupIdAndRole(user.getEmail(), groupId, GroupRole.OWNER);
        if (!isPayer && !isOwner) throw new ForbiddenException("Only the payer or the group owner can delete this settlement.");

        settlementRepository.delete(settlement);
    }
}
