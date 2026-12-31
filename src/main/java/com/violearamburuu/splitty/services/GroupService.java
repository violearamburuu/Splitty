package com.violearamburuu.splitty.services;

import com.violearamburuu.splitty.exception.BadRequestException;
import com.violearamburuu.splitty.exception.ConflictException;
import com.violearamburuu.splitty.exception.ForbiddenException;
import com.violearamburuu.splitty.exception.NotFoundException;
import com.violearamburuu.splitty.model.*;
import com.violearamburuu.splitty.repository.*;
import jakarta.transaction.Transactional;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class GroupService {
    private final GroupRepository groupRepository;
    private final GroupMembershipRepository groupMembershipRepository;
    private final BalanceService balanceService;
    private final ExpenseRepository expenseRepository;
    private final ExpenseShareRepository expenseShareRepository;
    private final SettlementRepository settlementRepository;

    public GroupService (GroupRepository groupRepository, GroupMembershipRepository groupMembershipRepository, BalanceService balanceService, ExpenseRepository expenseRepository, ExpenseShareRepository expenseShareRepository, SettlementRepository settlementRepository){
        this.groupRepository = groupRepository;
        this.groupMembershipRepository = groupMembershipRepository;
        this.balanceService = balanceService;
        this.expenseRepository = expenseRepository;
        this.expenseShareRepository = expenseShareRepository;
        this.settlementRepository = settlementRepository;
    }

    @Transactional
    public Group createGroup(String name, String description, User owner){
        if (name == null || name.isBlank()) throw new BadRequestException("Group name can't be empty.");

        Group group = new Group(name, description);
        GroupMembership membership = new GroupMembership(owner, group, GroupRole.OWNER);

        groupRepository.save(group);
        groupMembershipRepository.save(membership);

        return group;
    }

    public Group findGroupById(long id){
        return groupRepository.findById(id).orElseThrow(() -> new NotFoundException("This group does not exist."));
    }


    public List<User> getAllGroupMembers(Group group){
        List<GroupMembership> memberships = groupMembershipRepository.findByGroup(group);
        List<User> members = new ArrayList<User>();
        for (GroupMembership membership : memberships){
            members.add(membership.getUser());
        }
        return members;
    }

    public GroupMembership addMemberToGroup(User currentUser, User addedMember, Group group){
        GroupMembership membership = groupMembershipRepository.findByUserAndGroup(currentUser, group).orElseThrow(() -> new ForbiddenException("This user doesn't belong to given group"));
        if (membership.getRole() != GroupRole.OWNER) throw new ForbiddenException("This user isn't the group's owner");
        if (groupMembershipRepository.findByUserAndGroup(addedMember, group).isPresent()) throw new ConflictException("This user already belongs to this group.");

        GroupMembership newMembership = new GroupMembership(addedMember, group, GroupRole.MEMBER);
        try {
            groupMembershipRepository.save(newMembership);
        } catch (DataIntegrityViolationException e) {
            throw new ConflictException("This user already belongs to this group.");
        }
        return newMembership;
    }

    public void removeMemberFromGroup(User currentUser, User member, Group group){
        GroupMembership currentUserMembership = groupMembershipRepository.findByUserAndGroup(currentUser, group).orElseThrow(() -> new ForbiddenException("This user doesn't belong to given group"));
        GroupMembership userMembership = groupMembershipRepository.findByUserAndGroup(member, group).orElseThrow(() -> new NotFoundException("This user does not belong to this group."));
        boolean isSelf = currentUser.getId() == member.getId();
        if (!isSelf && currentUserMembership.getRole() != GroupRole.OWNER) throw new ForbiddenException("Only the owner can remove other members.");
        if (userMembership.getRole() == GroupRole.OWNER) throw new ConflictException("The owner must transfer ownership before leaving.");
        if (balanceService.calculateBalances(group).get(member).signum() != 0) throw new ConflictException("This member has an unsettled balance.");
        groupMembershipRepository.delete(userMembership);
    }

    public GroupRole getUserRole(User user, Group group){
        GroupMembership membership = groupMembershipRepository.findByUserAndGroup(user, group).orElseThrow(() -> new ForbiddenException("This user does not belong to this group."));
        return membership.getRole();
    }

    public List<GroupMembership> findByUser(User user){
        return groupMembershipRepository.findByUser(user);
    }

    public List<GroupMembership> findByGroup(Group group) {
        return groupMembershipRepository.findByGroup(group);
    }

    public Group updateGroup(long groupId, String name, String description){
        if (name != null && name.isBlank()) throw new BadRequestException("Group name can't be empty.");
        Group group = findGroupById(groupId);
        if (name != null) group.setName(name);
        if (description != null) group.setDescription(description);
        return groupRepository.save(group);
    }

    @Transactional
    public void deleteGroup(Group group, User user){
        GroupMembership membership = groupMembershipRepository.findByUserAndGroup(user, group).orElseThrow(() -> new ForbiddenException("This user does not belong to this group."));
        if (membership.getRole() != GroupRole.OWNER) throw new ForbiddenException("Group can only be deleted by their owner.");
        if (!balanceService.isSettled(group)) throw new ConflictException("This group has unsettled balances.");

        expenseShareRepository.deleteAllByExpenseGroup(group);
        expenseRepository.deleteAllByGroup(group);
        settlementRepository.deleteAllByGroup(group);
        groupMembershipRepository.deleteAllByGroup(group);
        groupRepository.delete(group);
    }

    @Transactional
    public void transferOwnership(Group group, User currentOwner, User newOwner){
        GroupMembership currentOwnerMembership = groupMembershipRepository.findByUserAndGroup(currentOwner, group).orElseThrow(() -> new ForbiddenException("This user does not belong to this group."));
        GroupMembership newOwnerMembership = groupMembershipRepository.findByUserAndGroup(newOwner, group).orElseThrow(() -> new NotFoundException("This user does not belong to this group."));
        if (currentOwnerMembership.getRole() != GroupRole.OWNER) throw new ForbiddenException("Ownership can only be transferred by an owner.");
        currentOwnerMembership.setRole(GroupRole.MEMBER);
        newOwnerMembership.setRole(GroupRole.OWNER);
    }
}
