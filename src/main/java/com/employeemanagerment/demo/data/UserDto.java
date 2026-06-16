package com.employeemanagerment.demo.data;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.*;

@Data
@NoArgsConstructor
public class UserDto {
    private Long id;
    private String email;
    private String name;
    // Accept passwords in requests, but never include them in API responses.
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
    private String password;
    private String role;
}
