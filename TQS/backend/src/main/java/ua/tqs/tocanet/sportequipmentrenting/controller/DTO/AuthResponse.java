package ua.tqs.tocanet.sportequipmentrenting.controller.DTO;


public class AuthResponse {
    private Long userId;
    private String name;
    private String email;
    private boolean isOwner;
    private boolean isRenter;
    private boolean isAdmin;
    private String token;

    // construtor + getters/setters

    public AuthResponse() {
    }
    
    public AuthResponse(Long userId, String name, String email,
                        boolean isOwner, boolean isRenter, boolean isAdmin, String token) {
        this.userId = userId;
        this.name = name;
        this.email = email;
        this.isOwner = isOwner;
        this.isRenter = isRenter;
        this.token = token;
        this.isAdmin = isAdmin;

    }

    
    public Long getUserId() {return userId;}
    public String getName() {return name;}
    public String getEmail() {return email;}
    public boolean isOwner() {return isOwner;}
    public boolean isRenter() {return isRenter;}
    public String getToken() {return token;}
    public boolean isAdmin() {return isAdmin;}
    public void setUserId(Long userId) {this.userId = userId;}
    public void setName(String name) {this.name = name;}
    public void setEmail(String email) {this.email = email;}
    public void setAsOwner(boolean asOwner) {isOwner = asOwner;}
    public void setAsRenter(boolean asRenter) {isRenter = asRenter;}
    public void setAsAdmin(boolean asAdmin) {isAdmin = asAdmin;}
    public void setToken(String token) {this.token = token;}

}
