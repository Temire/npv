package org.pario.npv.dtos;

public class LoginUserDto {
    private String email;
    private String password;
    /**
     * The sign-in should survive the browser closing and last for the remembered
     * session lifetime. Absent or false means an ordinary session that ends on
     * inactivity and at the shorter absolute limit.
     */
    private boolean rememberMe;

    public boolean isRememberMe() {
        return rememberMe;
    }

    public LoginUserDto setRememberMe(boolean rememberMe) {
        this.rememberMe = rememberMe;
        return this;
    }

    public String getEmail() {
        return email;
    }

    public LoginUserDto setEmail(String email) {
        this.email = email;
        return this;
    }

    public String getPassword() {
        return password;
    }

    public LoginUserDto setPassword(String password) {
        this.password = password;
        return this;
    }

    @Override
    public String toString() {
        return "LoginUserDto{" +
                "email='" + email + '\'' +
                ", password='" + password + '\'' +
                '}';
    }
}
