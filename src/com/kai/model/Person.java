package com.kai.model;

public abstract class Person {
    private String kode;
    private String nama;
    private String noHP;
    private String username;
    private String password;

    public Person(String kode, String nama, String noHP, String username, String password) {
        this.kode = kode;
        this.nama = nama;
        this.noHP = noHP;
        this.username = username;
        this.password = password;
    }

    public Person() {
    }

    public void setKode(String kode) {
        this.kode = kode;
    }

    public String getKode() {
        return kode;
    }

    public void setNama(String nama) {
        this.nama = nama;
    }

    public String getNama() {
        return nama;
    }

    public void setNoHP(String noHP) {
        this.noHP = noHP;
    }

    public String getNoHP() {
        return noHP;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getUsername() {
        return username;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getPassword() {
        return password;
    }

    public String getInfoDasar() {
        return kode + " - " + nama + " (" + noHP + ")";
    }

    public boolean validate() {
        return kode != null && !kode.isBlank()
                && nama != null && !nama.isBlank()
                && username != null && !username.isBlank()
                && password != null && !password.isBlank();
    }

    public abstract String getJenisPengguna();
}