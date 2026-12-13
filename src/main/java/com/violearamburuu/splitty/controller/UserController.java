package com.violearamburuu.splitty.controller;

import com.violearamburuu.splitty.DTO.SettlementResponse;
import com.violearamburuu.splitty.model.Settlement;
import com.violearamburuu.splitty.model.User;
import com.violearamburuu.splitty.DTO.CreateUserRequest;
import com.violearamburuu.splitty.DTO.UserResponse;
import com.violearamburuu.splitty.services.SettlementService;
import com.violearamburuu.splitty.services.UserService;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.List;

@RestController
@RequestMapping("/users")
public class UserController {
    private final UserService userService;
    private final SettlementService settlementService;

    public UserController(UserService userService, SettlementService settlementService) {
        this.userService = userService;
        this.settlementService = settlementService;
    }

    @GetMapping("/me")
    public UserResponse getUser(Principal principal){
        User user = userService.findUserByEmail(principal.getName());
        return new UserResponse(user.getId(), user.getName(), user.getEmail());
    }

    @GetMapping("/me/settlements")
    public List<SettlementResponse> getSettlements(Principal principal){
        User user = userService.findUserByEmail(principal.getName());
        return settlementService.listSettlementsByUser(user).stream().map(s -> new SettlementResponse(s.getId(), s.getFromUser().getId(), s.getFromUser().getName(), s.getToUser().getId(), s.getToUser().getName(), s.getGroup().getId(), s.getAmount(), s.getDate())).toList();
    }

}
