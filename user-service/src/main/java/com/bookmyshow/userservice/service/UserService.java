package com.bookmyshow.userservice.service;


import com.bookmyshow.userservice.dto.AuthResponse;
import com.bookmyshow.userservice.dto.LoginRequest;
import com.bookmyshow.userservice.dto.RegisterRequest;
import com.bookmyshow.userservice.entity.User;
import com.bookmyshow.userservice.event.UserRegisteredEvent;
import com.bookmyshow.userservice.exception.ApiException;
import com.bookmyshow.userservice.repository.UserRepository;
import com.bookmyshow.userservice.security.JwtUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;

@Slf4j
@Service
@RequiredArgsConstructor
public class UserService {

    private static final String USER_REGISTERED_TOPIC="user.registered";

    private final PasswordEncoder passwordEncoder;
    private final UserRepository repository;
    private final KafkaTemplate<String,String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final JwtUtil jwtUtil;


    public AuthResponse register(RegisterRequest request){
        log.info("Register request for email : {}",request.getEmail());
        if (repository.existsByEmail(request.getEmail())){
                    throw new ApiException(HttpStatus.CONFLICT,"This mail is Already Register");
        }

        User user= User.builder()
                .name(request.getName())
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .build();

        User savedUser=repository.save(user);
        publishUserRegisteredEvent(savedUser);

        return mapToResponse(savedUser); //this is sed to mapToResponse to generate the Access Token (JWT) for this person
    }


    public AuthResponse login(LoginRequest request){
        log.info("login Attempt for email: {}",request.getEmail());

    }



    public void publishUserRegisteredEvent(User user){
        try{
            UserRegisteredEvent event=new UserRegisteredEvent();
            event.setUserId(user.getId());
            event.setName(user.getName());
            event.setEmail(user.getEmail());

            kafkaTemplate.send(USER_REGISTERED_TOPIC,objectMapper.writeValueAsString(event));
            log.info("Publsihed user.registred event for {}",user.getEmail());

        }catch (Exception e){
            log.error("Publsihed user.registred event for {}",e.getMessage());
        }

    }

    private AuthResponse mapToResponse(User user){
        AuthResponse response=AuthResponse.builder()
                .userId(user.getId())
                .email(user.getEmail())
                .name(user.getName())
                .AccessToken()
                .build();


    }


}
