package ECom.ec_proj.user.dto;

import ECom.ec_proj.user.User;

public class UserResponse {
    private Long id;
    private String username;
    private String email;
    private String address;
    private boolean isAdmin;

    public UserResponse(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.email = user.getEmail();
        this.address = user.getAddress();
        this.isAdmin = user.checkAdmin();
    }

    public Long getId() { return id; }
    public String getUsername() { return username; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public boolean isAdmin() { return isAdmin; }
}