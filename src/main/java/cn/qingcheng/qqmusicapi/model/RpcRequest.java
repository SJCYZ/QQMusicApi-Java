package cn.qingcheng.qqmusicapi.model;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

public class RpcRequest {
    @NotBlank
    private String module;

    @NotBlank
    private String method;

    @NotNull
    private Map<String, Object> params;

    private Boolean enableSign;
    private String cookie;

    public String getModule() { return module; }
    public void setModule(String module) { this.module = module; }

    public String getMethod() { return method; }
    public void setMethod(String method) { this.method = method; }

    public Map<String, Object> getParams() { return params; }
    public void setParams(Map<String, Object> params) { this.params = params; }

    public Boolean getEnableSign() { return enableSign; }
    public void setEnableSign(Boolean enableSign) { this.enableSign = enableSign; }

    public String getCookie() { return cookie; }
    public void setCookie(String cookie) { this.cookie = cookie; }
}
