package com.gymcrm.model;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public abstract class User implements Identifiable {

    private Long userId;
    private String firstName;
    private String lastName;
    private String username;
    private String password;
    private boolean active = true;

    @Override
    public Long getId() {
        return userId;
    }

    @Override
    public void setId(Long id) {
        this.userId = id;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "{userId=" + userId + ", username=" + username + ", active=" + active + "}";
    }
}
