package ua.tqs.tocanet.sportequipmentrenting.controller.DTO;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public class RegisterRequest {

    @NotBlank
    private String name;

    @NotBlank
    @Email
    private String email;

    @NotBlank
    private String password;

    private boolean owner;
    private boolean renter;
    private boolean admin;

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public boolean isOwner() { return owner; }
    public void setAsOwner(boolean asOwner) { this.owner = asOwner; }

    public boolean isRenter() { return renter; }
    public void setAsRenter(boolean asRenter) { this.renter = asRenter; }

    public boolean isAdmin() { return admin; }
    public void setAsAdmin(boolean asAdmin) { this.admin = asAdmin; }
}
