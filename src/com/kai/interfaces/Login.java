package com.kai.interfaces;

public interface Login {
    void signUp();
    boolean signIn(String username, String password);
    void signOut();
}