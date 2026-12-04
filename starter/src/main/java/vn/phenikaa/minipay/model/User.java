package vn.phenikaa.minipay.model;

public record User(long id, String name, String pwHash, Role role) {
    public boolean isAdmin() { return role == Role.ADMIN; }
}
