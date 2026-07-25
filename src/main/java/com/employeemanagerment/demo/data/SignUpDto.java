package com.employeemanagerment.demo.data;

import com.employeemanagerment.demo.entity.Roles;
import lombok.Data;

import java.util.Set;

@Data
public class SignUpDto {
    private String email;
    private String password;
    private String name;
    private Set<Roles> roles;
}
