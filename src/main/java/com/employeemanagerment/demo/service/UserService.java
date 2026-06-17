package com.employeemanagerment.demo.service;

import com.employeemanagerment.demo.data.UserDto;
import com.employeemanagerment.demo.entity.UserEntity;
import com.employeemanagerment.demo.repo.UserRepo;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import javax.swing.text.html.Option;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class UserService implements UserDetailsService {

    private final UserRepo userRepository;
    private final ModelMapper modelMapper;
    private final PasswordEncoder passwordEncoder;

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        // Spring Security calls this during login to load the stored username, password, and roles.
        return userRepository.findByUsername(username).orElseThrow(() -> new UsernameNotFoundException("User not found with username: " + username));
    }

    public UserEntity findById(Long id) {
        return userRepository.findById(id).orElseThrow(() -> new UsernameNotFoundException("User not found with id: " + id));
    }


    public List<UserDto> getAllEmployees() {
        List<UserEntity> employees = userRepository.findAll();
        return employees.stream()
                .map(employee -> modelMapper.map(employee, UserDto.class))
                .toList();
    }

    public Optional<UserDto> getEmployeeById(Long id) {
        UserEntity employee = userRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Employee not found with id: " + id));
        UserDto userDto= modelMapper.map(employee, UserDto.class);
        return Optional.of(userDto);
    }

    public UserDto createEmployee(UserDto userDto) {
        UserEntity employee = new UserEntity();
        employee.setUsername(userDto.getName());
        employee.setEmail(userDto.getEmail());
        employee.setPassword(passwordEncoder.encode(userDto.getPassword()));
        employee.setRole(userDto.getRole());

        UserEntity savedEmployee = userRepository.save(employee);
        return modelMapper.map(savedEmployee, UserDto.class);
    }

    public UserDto updateEmployee(Long id, UserDto userDto) {
        UserEntity existingEmployee = userRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Employee not found with id: " + id));

        existingEmployee.setUsername(userDto.getName());
        existingEmployee.setEmail(userDto.getEmail());
        // Re-encode the password whenever the client sends a new password value.
        existingEmployee.setPassword(passwordEncoder.encode(userDto.getPassword()));
        existingEmployee.setRole(userDto.getRole());

        UserEntity updatedEmployee = userRepository.save(existingEmployee);
        return modelMapper.map(updatedEmployee, UserDto.class);
    }

    public void deleteEmployee(Long id) {
        UserEntity existingEmployee = userRepository.findById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Employee not found with id: " + id));
        userRepository.delete(existingEmployee);
    }
}
