package com.example.projectbase.service.impl;

import com.example.projectbase.constant.ErrorMessage;
import com.example.projectbase.domain.dto.common.DataMailDto;
import com.example.projectbase.domain.dto.request.user.GetEmailDto;
import com.example.projectbase.domain.dto.request.user.VerifyCodeDto;
import com.example.projectbase.domain.entity.User;
import com.example.projectbase.exception.extended.NotFoundException;
import com.example.projectbase.repository.UserRepository;
import com.example.projectbase.service.MailService;
import com.example.projectbase.util.SendMailUtil;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.coyote.BadRequestException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.Duration;
import java.util.HashMap;
import java.util.Map;

@Service
public class MailServiceImpl implements MailService {

    // Giảm hạn chế để tiện test
    private static final int MAX_SEND_COUNT_PER_HOUR = 20; // gửi tối đa 20 lần / giờ
    private static final Duration COUNT_TTL = Duration.ofHours(1);
    private static final Duration BAN_TTL = Duration.ofSeconds(30); // chỉ bị ban 30s khi quá giới hạn
    private static final Duration CODE_TTL = Duration.ofMinutes(5);

    @Autowired
    private SendMailUtil sendMailUtil;

    @Autowired
    private StringRedisTemplate redisTemplate;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Value("${front.end.url}")
    private String frontEndUrl;

    public String sendMail(GetEmailDto email) throws Exception {
        ServletRequestAttributes requestAttributes =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        HttpServletRequest request = requestAttributes.getRequest();
        String ip = request.getRemoteAddr();

        // Kiểm tra IP có đang bị chặn không
        String banKey = "mail:ban:" + ip;
        if (redisTemplate.hasKey(banKey)) {
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too much request, comeback later"
            );
        }

        // Đếm số lần gửi từ IP này
        String countKey = "mail:count:" + ip;
        Long count = redisTemplate.opsForValue().increment(countKey);
        if (count == 1L) {
            redisTemplate.expire(countKey, COUNT_TTL);
        }

        // Nếu vượt giới hạn thì chặn IP
        if (count > MAX_SEND_COUNT_PER_HOUR) {
            redisTemplate.opsForValue().set(banKey, "1", BAN_TTL);
            throw new ResponseStatusException(
                    HttpStatus.TOO_MANY_REQUESTS,
                    "Too much request, Your IP has been banned temporarily."
            );
        }

        // Tạo code ngẫu nhiên
        String code = String.format("%06d", new SecureRandom().nextInt(1_000_000));

        // Kiểm tra email tồn tại
        User user = userRepository.findByEmail(email.getEmail())
                .orElseThrow(() -> new NotFoundException(ErrorMessage.User.ERR_NOT_FOUND_ID,
                        new String[]{email.getEmail()}));

        String resetLink = frontEndUrl + "/ChangePassword?email=" + email.getEmail() + "&?code=" + code;

        Map<String, Object> props = new HashMap<>();
        props.put("resetLink", resetLink);
        props.put("email", email.getEmail());
        props.put("username", user.getUsername());
        props.put("appName", "Hit-LC");
        props.put("validTime", "15 phút");

        DataMailDto data = DataMailDto.builder()
                .to(email.getEmail())
                .content("Your Verification Code: " + code)
                .subject("Verification Code")
                .properties(props)
                .build();

        sendMailUtil.sendEmailWithHTML(data, "otp.html");

        // Xóa code cũ nếu có
        String codeKey = "mail:code:" + email.getEmail();
        redisTemplate.delete(codeKey);

        // Lưu code mới
        redisTemplate.opsForValue().set(codeKey, code, CODE_TTL);

        return "Send code successfully";
    }

    @Override
    public String verifyEmail(VerifyCodeDto verifyCode) throws BadRequestException {
        ServletRequestAttributes attrs =
                (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
        if (attrs == null) {
            throw new BadRequestException("Unable to determine client IP");
        }
        HttpServletRequest request = attrs.getRequest();
        String ip = request.getRemoteAddr();

        String banKey = "mail:ban:" + ip;
        if (Boolean.TRUE.equals(redisTemplate.hasKey(banKey))) {
            throw new BadRequestException("Too many failed attempts. Your IP is temporarily blocked.");
        }

        String codeKey = "mail:code:" + verifyCode.getEmail();
        String cached = redisTemplate.opsForValue().get(codeKey);
        if (cached == null) {
            throw new BadRequestException("The code has expired or was never sent.");
        }

        if (!cached.equals(verifyCode.getCode())) {
            String attemptsKey = "mail:attempts:" + ip;
            Long fails = redisTemplate.opsForValue().increment(attemptsKey);
            if (fails == 1L) {
                redisTemplate.expire(attemptsKey, Duration.ofMinutes(10));
            }

            if (fails >= 15) {
                redisTemplate.opsForValue().set(banKey, "1", Duration.ofMinutes(2));
                redisTemplate.delete(attemptsKey);
                throw new BadRequestException("Too many incorrect codes. Your IP has been blocked temporarily.");
            }

            throw new BadRequestException("Invalid verification code. You have failed " + fails + " times.");
        }

        redisTemplate.delete(codeKey);
        redisTemplate.delete("mail:attempts:" + ip);

        try {
            userRepository.updatePasswordByEmail(
                    verifyCode.getEmail(),
                    passwordEncoder.encode(verifyCode.getNewPassword())
            );
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not update password");
        }

        return "Password changed successfully";
    }
}