package com.example.demo.service;

import com.example.demo.dto.EmployeeRequestDTO;
import com.example.demo.dto.EmployeeResponseDTO;
import com.example.demo.entity.Employee;
import com.example.demo.exception.DuplicateEmailException;
import com.example.demo.exception.ResourceNotFoundException;
import com.example.demo.repository.EmployeeRepository;
import com.example.demo.service.EmployeeService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EmployeeServiceImpl implements EmployeeService {

    private final EmployeeRepository employeeRepository;

    @Override
    public EmployeeResponseDTO createEmployee(EmployeeRequestDTO requestDTO) {
        if (employeeRepository.existsByEmail(requestDTO.getEmail())) {
            throw new DuplicateEmailException("Email đã tồn tại trong hệ thống");
        }

        Employee employee = mapToEntity(requestDTO);
        employee.setHashedPassword(hashPassword(requestDTO.getPassword()));

        Employee savedEmployee = employeeRepository.save(employee);
        return mapToResponseDTO(savedEmployee);
    }

    @Override
    public List<EmployeeResponseDTO> getAllEmployees() {
        return employeeRepository.findAll()
                .stream()
                .map(this::mapToResponseDTO)
                .collect(Collectors.toList());
    }

    @Override
    public EmployeeResponseDTO getEmployeeById(Long id) {
        Employee employee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên với ID: " + id));
        return mapToResponseDTO(employee);
    }

    @Override
    public EmployeeResponseDTO updateEmployee(Long id, EmployeeRequestDTO requestDTO) {
        Employee existingEmployee = employeeRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy nhân viên với ID: " + id));

        // Kiểm tra email trùng (ngoại trừ chính nó)
        if (employeeRepository.existsByEmailAndIdNot(requestDTO.getEmail(), id)) {
            throw new DuplicateEmailException("Email đã tồn tại trong hệ thống");
        }

        // Cập nhật thông tin (không thay đổi email)
        existingEmployee.setFullName(requestDTO.getFullName());
        existingEmployee.setDateOfBirth(requestDTO.getDateOfBirth());
        existingEmployee.setGender(requestDTO.getGender());
        existingEmployee.setPhoneNumber(requestDTO.getPhoneNumber());
        existingEmployee.setActive(requestDTO.getActive());

        // Nếu có mật khẩu mới thì hash và cập nhật
        if (requestDTO.getPassword() != null && !requestDTO.getPassword().trim().isEmpty()) {
            existingEmployee.setHashedPassword(hashPassword(requestDTO.getPassword()));
        }

        Employee updatedEmployee = employeeRepository.save(existingEmployee);
        return mapToResponseDTO(updatedEmployee);
    }

    @Override
    public void deleteEmployee(Long id) {
        if (!employeeRepository.existsById(id)) {
            throw new ResourceNotFoundException("Không tìm thấy nhân viên với ID: " + id);
        }
        employeeRepository.deleteById(id);
    }

    // Simple password hashing using SHA-256 (for demo purposes)
    private String hashPassword(String password) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(password.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }

    private Employee mapToEntity(EmployeeRequestDTO requestDTO) {
        Employee employee = new Employee();
        employee.setFullName(requestDTO.getFullName());
        employee.setEmail(requestDTO.getEmail());
        employee.setDateOfBirth(requestDTO.getDateOfBirth());
        employee.setGender(requestDTO.getGender());
        employee.setPhoneNumber(requestDTO.getPhoneNumber());
        employee.setActive(requestDTO.getActive());
        return employee;
    }

    private EmployeeResponseDTO mapToResponseDTO(Employee employee) {
        EmployeeResponseDTO responseDTO = new EmployeeResponseDTO();
        responseDTO.setId(employee.getId());
        responseDTO.setFullName(employee.getFullName());
        responseDTO.setEmail(employee.getEmail());
        responseDTO.setDateOfBirth(employee.getDateOfBirth());
        responseDTO.setGender(employee.getGender());
        responseDTO.setPhoneNumber(employee.getPhoneNumber());
        responseDTO.setActive(employee.getActive());
        responseDTO.setCreatedAt(employee.getCreatedAt());
        responseDTO.setUpdatedAt(employee.getUpdatedAt());
        return responseDTO;
    }
}