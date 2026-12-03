package com.travelguard.controller;

import com.travelguard.service.AuthService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth/admin")
@PreAuthorize("hasRole('ADMIN')")      // for all the methods from the class
public class AdminController {

    private final AuthService authService;

    public AdminController(AuthService authService) {
        this.authService = authService;
    }

    @PutMapping("/users/{username}/roles")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void changeRoles(@PathVariable String username,
                            @Valid @RequestBody ChangeRolesRequest request) {
        authService.changeRoles(username, request.roles());
    }
}