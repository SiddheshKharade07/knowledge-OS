package com.example.KnowledgeOS.service.impl;

import com.example.KnowledgeOS.dto.AuthResponse;
import com.example.KnowledgeOS.dto.UserProfileResponse;
import com.example.KnowledgeOS.dto.request.LoginRequest;
import com.example.KnowledgeOS.dto.request.SignupRequest;
import com.example.KnowledgeOS.entity.User;
import com.example.KnowledgeOS.enums.UserRole;
import com.example.KnowledgeOS.mapper.UserMapper;
import com.example.KnowledgeOS.repository.UserRepository;
import com.example.KnowledgeOS.security.AuthUtil;
import com.example.KnowledgeOS.service.AuthService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserRepository userRepository;
    private final AuthUtil authUtil;
    private final UserMapper userMapper;
    private final AuthenticationManager authenticationManager;
    private final PasswordEncoder passwordEncoder;

    @Override
    public AuthResponse login(LoginRequest loginRequest) {
        Authentication authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(loginRequest.email(), loginRequest.password())
        );

        User user = (User) authentication.getPrincipal();
        String token = authUtil.generateAccessToken(user);
        UserProfileResponse userProfileResponse = userMapper.toUserProfileResponse(user);

        return new AuthResponse(token, userProfileResponse);
    }

    @Override
    public void signup() {

        String password = passwordEncoder.encode("admin123");

        User user = User.builder()
                .username("admin")
                .userRole(UserRole.ADMIN)
                .active(true)
                .email("admin123@gmail.com")
                .password(password)
                .build();

        userRepository.save(user);
    }
}
