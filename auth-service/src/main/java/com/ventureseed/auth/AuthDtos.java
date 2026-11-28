package com.ventureseed.auth;
import jakarta.validation.constraints.*; 
public class AuthDtos {
 public record Register(@NotBlank String name,String gender,@Email @NotBlank String email,@Size(min=8) String password,@NotNull Role role){}
 public record Login(@Email @NotBlank String email,@NotBlank String password){}
 public record Token(String accessToken,String tokenType,long expiresIn,Long userId,String role){}
 public record Profile(Long userId,String name,String email,String role,boolean active){}
}