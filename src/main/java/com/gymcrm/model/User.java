package com.gymcrm.model;

public abstract class User implements Identifiable {

    private Long userId;
    private String firstName;
    private String lastName;
    private String username;
    private String password;
    private boolean active = true;

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    @Override
    public Long getId() {
        return userId;
    }

    @Override
    public void setId(Long id) {
        this.userId = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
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

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    protected void copyInto(User target) {
        target.userId = userId;
        target.firstName = firstName;
        target.lastName = lastName;
        target.username = username;
        target.password = password;
        target.active = active;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{userId=" + userId + ", username=" + username + ", active=" + active + "}";
    }
}
