package cn.qingcheng.qqmusicapi.model;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public class BatchRequest {
    @NotEmpty
    @Valid
    private List<RpcRequest> requests;

    private Boolean enableSign;
    private String cookie;

    public List<RpcRequest> getRequests() { return requests; }
    public void setRequests(List<RpcRequest> requests) { this.requests = requests; }

    public Boolean getEnableSign() { return enableSign; }
    public void setEnableSign(Boolean enableSign) { this.enableSign = enableSign; }

    public String getCookie() { return cookie; }
    public void setCookie(String cookie) { this.cookie = cookie; }
}
