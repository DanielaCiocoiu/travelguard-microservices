package com.mentoring.controller;

import com.mentoring.model.ERole;
import jakarta.validation.constraints.NotEmpty;

import java.util.Set;

public record ChangeRolesRequest(@NotEmpty Set<ERole> roles) {}


