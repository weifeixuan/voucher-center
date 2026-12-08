package com.example.voucher.module.system.infrastructure.entity;

import java.time.LocalDateTime;

/** sys_user 持久化对象。 */
public class SysUserRow {

    private Long id;
    private Long tenantId;
    private String username;
    private String passwordHash;
    private String realName;
    private String userType;
    private String status;
    private Integer loginFailCount;
    private LocalDateTime lockEndTime;
    private Boolean mustChangePwd;
    private LocalDateTime lastLoginTime;
    private Integer rowVersion;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getTenantId() { return tenantId; }
    public void setTenantId(Long tenantId) { this.tenantId = tenantId; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getRealName() { return realName; }
    public void setRealName(String realName) { this.realName = realName; }
    public String getUserType() { return userType; }
    public void setUserType(String userType) { this.userType = userType; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public Integer getLoginFailCount() { return loginFailCount; }
    public void setLoginFailCount(Integer loginFailCount) { this.loginFailCount = loginFailCount; }
    public LocalDateTime getLockEndTime() { return lockEndTime; }
    public void setLockEndTime(LocalDateTime lockEndTime) { this.lockEndTime = lockEndTime; }
    public Boolean getMustChangePwd() { return mustChangePwd; }
    public void setMustChangePwd(Boolean mustChangePwd) { this.mustChangePwd = mustChangePwd; }
    public LocalDateTime getLastLoginTime() { return lastLoginTime; }
    public void setLastLoginTime(LocalDateTime lastLoginTime) { this.lastLoginTime = lastLoginTime; }
    public Integer getRowVersion() { return rowVersion; }
    public void setRowVersion(Integer rowVersion) { this.rowVersion = rowVersion; }
}
