package scms.dto;

import scms.entity.Role;

public class AuthResponseDTO {

    private String token;
    private Long id;
    private String email;
    private Role role;

    public AuthResponseDTO(String token, Long id,
                           String email, Role role) {
        this.token = token;
        this.id = id;
        this.email = email;
        this.role = role;
    }

    public String getToken() {
        return token;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public Role getRole() {
        return role;
    }
}