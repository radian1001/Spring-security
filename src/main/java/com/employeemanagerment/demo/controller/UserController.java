package com.employeemanagerment.demo.controller;

import com.employeemanagerment.demo.data.UserDto;
import com.employeemanagerment.demo.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Optional;

@RestController
@RequiredArgsConstructor
public class UserController {
    private final UserService userService;

    // Returns all employee/user records as DTOs instead of exposing the JPA entity directly.
    @GetMapping("/employees")
    public ResponseEntity<List<UserDto>> getAllEmployees() {
        List<UserDto> employees = userService.getAllEmployees();
        return ResponseEntity.ok(employees);
    }

    @GetMapping("/employees/{id}")
    public ResponseEntity<Optional<UserDto>> getEmployeeById(@PathVariable Long id) {
        Optional<UserDto> employee = userService.getEmployeeById(id);
        return ResponseEntity.ok(employee);
    }

    @PostMapping("/employees")
    public ResponseEntity<UserDto> createEmployee(@RequestBody UserDto userDto) {
        // The service layer handles password encoding before saving the new user.
        UserDto createdEmployee = userService.createEmployee(userDto);
        return ResponseEntity.ok(createdEmployee);
    }

    @PutMapping("/employees/{id}")
    public ResponseEntity<UserDto> updateEmployee(@PathVariable Long id, @RequestBody UserDto userDto) {
        UserDto updatedEmployee = userService.updateEmployee(id, userDto);
        return ResponseEntity.ok(updatedEmployee);
    }

    @DeleteMapping("/employees/{id}")
    public ResponseEntity<Void> deleteEmployee(@PathVariable Long id) {
        userService.deleteEmployee(id);
        return ResponseEntity.noContent().build();
    }
}
