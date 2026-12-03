package com.travelguard.controller;

import com.travelguard.model.ERole;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record ChangeRolesRequest(@NotEmpty Set<ERole> roles) {}


