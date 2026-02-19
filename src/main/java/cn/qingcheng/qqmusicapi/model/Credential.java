package cn.qingcheng.qqmusicapi.model;

import jakarta.validation.constraints.NotBlank;

public class Credential {
    @NotBlank
    private String cookie;

    public Credential() {}

    public Credential(String cookie) { this.cookie = cookie; }

    public String getCookie() { return cookie; }
    public void setCookie(String cookie) { this.cookie = cookie; }
}
