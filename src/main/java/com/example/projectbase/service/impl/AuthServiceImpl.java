package com.example.projectbase.service.impl;

import com.example.projectbase.constant.ErrorMessage;
import com.example.projectbase.domain.dto.request.auth.LoginRequestDto;
import com.example.projectbase.domain.dto.request.auth.TokenRefreshRequestDto;
import com.example.projectbase.domain.dto.response.CommonResponseDto;
import com.example.projectbase.domain.dto.response.auth.LoginResponseDto;
import com.example.projectbase.domain.dto.response.auth.TokenRefreshResponseDto;
import com.example.projectbase.domain.dto.response.classes.TotalResponse;
import com.example.projectbase.domain.entity.User;
import com.example.projectbase.exception.extended.InternalServerException;
import com.example.projectbase.exception.extended.UnauthorizedException;
import com.example.projectbase.repository.ClassRepository;
import com.example.projectbase.repository.UserRepository;
import com.example.projectbase.security.UserPrincipal;
import com.example.projectbase.security.jwt.JwtTokenProvider;
import com.example.projectbase.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.InternalAuthenticationServiceException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import jakarta.servlet.http.HttpServletRequest;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthServiceImpl implements AuthService {

  private final AuthenticationManager authenticationManager;
  private final JwtTokenProvider jwtTokenProvider;
  private final UserRepository userRepository;
  private final ClassRepository classRepository;

  @Override
  public LoginResponseDto login(LoginRequestDto request) {
    try {
      // 1. Xác thực username/password với Spring Security
      Authentication authentication = authenticationManager.authenticate(
              new UsernamePasswordAuthenticationToken(
                      request.getUsername(),
                      request.getPassword()
              )
      );

      // 2. Lưu context
      SecurityContextHolder.getContext().setAuthentication(authentication);

      // 3. Lấy principal (custom)
      UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

      // 4. Load lại User từ DB
      User user = userRepository.findById(userPrincipal.getId()).orElseThrow(
              () -> new UnauthorizedException(ErrorMessage.Auth.ERR_INCORRECT_USERNAME)
      );

      // 5. Sinh JWT
      String accessToken = jwtTokenProvider.generateToken(userPrincipal, Boolean.FALSE);
      String refreshToken = jwtTokenProvider.generateToken(userPrincipal, Boolean.TRUE);

      // 6. Check first login (có null-check)
      boolean isFirstLogin = false;
      if (user.getLastLogin() != null && user.getCreatedDate() != null) {
        isFirstLogin = user.getLastLogin().equals(user.getCreatedDate());
      }

      // 7. Trả về response
      return new LoginResponseDto(
              accessToken,
              refreshToken,
              userPrincipal.getId(),
              isFirstLogin,
              authentication.getAuthorities()
      );

    } catch (InternalAuthenticationServiceException | BadCredentialsException e) {
      // Sai username hoặc password
      throw new UnauthorizedException(ErrorMessage.Auth.ERR_INCORRECT_USERNAME);
    } catch (UnauthorizedException e) {
      // Ném lại nếu đã có Unauthorized
      throw e;
    } catch (Exception e) {
    log.error("Login failed with unexpected error: {}", e.getMessage(), e);
    throw new InternalServerException(ErrorMessage.Contest.INTERNAL_SERVER_ERROR);
  }

}


  @Override
  public TokenRefreshResponseDto refresh(TokenRefreshRequestDto request) {
    Authentication authentication = jwtTokenProvider.getAuthenticationByRefreshToken(request.getRefreshToken());
    SecurityContextHolder.getContext().setAuthentication(authentication);
    UserPrincipal userPrincipal = (UserPrincipal) authentication.getPrincipal();

    String accessToken = jwtTokenProvider.generateToken(userPrincipal, Boolean.FALSE);

    return new TokenRefreshResponseDto(accessToken, request.getRefreshToken());
  }

  @Override
  public CommonResponseDto logout(HttpServletRequest request) {
    return null;
  }

  @Override
  public TotalResponse getTotal() {
    Long totalClassCount = classRepository.count();
    Long totalAdminCount = userRepository.countAllByRole_Name("ROLE_ADMIN");
    Long totalUserCount = userRepository.countAllByRole_Name("ROLE_USER");

    return TotalResponse.builder()
            .totalAdmin(totalAdminCount)
            .totalClass(totalClassCount)
            .totalUser(totalUserCount)
            .build();
  }

}
