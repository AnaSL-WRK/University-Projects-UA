package ua.ies.movinfo.login;



//DTOs or Data Transfer Objects are objects that carry data between processes in order to reduce the number of methods calls
public class SignUpDto {

    private String email;
    private String username;
    private String password;
    
    public String getEmail() {
        return email;
    }
    public void setEmail(String email) {
        this.email = email;
    }
    public String getUsername() {
        return username;
    }
    public void setUsername(String username) {
        this.username = username;
    }
    public String getPassword() {
        return password;
    }
    public void setPassword(String password) {
        this.password = password;
    }

}
