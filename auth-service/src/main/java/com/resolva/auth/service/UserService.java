package com.resolva.auth.service;

import com.resolva.auth.dto.request.UpdateUserRoleRequest;
import com.resolva.auth.dto.request.UpdateUserStatusRequest;
import com.resolva.auth.dto.response.PageResponse;
import com.resolva.auth.dto.response.UserResponse;
import com.resolva.auth.entity.Role;
import com.resolva.auth.entity.User;
import com.resolva.auth.exception.ResourceNotFoundException;
import com.resolva.auth.mapper.UserMapper;
import com.resolva.auth.repository.UserRepository;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final UserMapper userMapper;

    @Transactional(readOnly = true)
    public UserResponse getById(UUID id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return userMapper.toResponse(user);
    }

    @Transactional(readOnly = true)
    public PageResponse<UserResponse> listUsers(Role role, int page, int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        PageRequest pageable = PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));

        Page<UserResponse> result = (role != null
                ? userRepository.findByRole(role, pageable)
                : userRepository.findAll(pageable))
                .map(userMapper::toResponse);

        return PageResponse.from(result);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> listActiveAgents() {
        return userRepository.findByRoleAndEnabledTrueOrderByNameAsc(Role.SUPPORT_AGENT)
                .stream()
                .map(userMapper::toResponse)
                .toList();
    }

    @Transactional
    public UserResponse updateRole(UUID id, UpdateUserRoleRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setRole(request.role());
        return userMapper.toResponse(userRepository.save(user));
    }

    @Transactional
    public UserResponse updateStatus(UUID id, UpdateUserStatusRequest request) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        user.setEnabled(request.enabled());
        return userMapper.toResponse(userRepository.save(user));
    }
}
