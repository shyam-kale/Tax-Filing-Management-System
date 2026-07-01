package com.taxsystem.model;

import java.sql.Timestamp;

public class User {
    private int id;
    private String username;
    private String passwordHash;
    private String email;
    private String fullName;
    private int roleId;
    private String roleName;
    private String businessName;
    private String taxId;
    private String phone;
    private String address;
    private boolean isActive;
    private Timestamp lastLogin;
    private Timestamp createdAt;

    public User() {}

    // Getters & Setters
    public int getId()                    { return id; }
    public void setId(int id)             { this.id = id; }

    public String getUsername()           { return username; }
    public void setUsername(String v)     { this.username = v; }

    public String getPasswordHash()       { return passwordHash; }
    public void setPasswordHash(String v) { this.passwordHash = v; }

    public String getEmail()              { return email; }
    public void setEmail(String v)        { this.email = v; }

    public String getFullName()           { return fullName; }
    public void setFullName(String v)     { this.fullName = v; }

    public int getRoleId()                { return roleId; }
    public void setRoleId(int v)          { this.roleId = v; }

    public String getRoleName()           { return roleName; }
    public void setRoleName(String v)     { this.roleName = v; }

    public String getBusinessName()       { return businessName; }
    public void setBusinessName(String v) { this.businessName = v; }

    public String getTaxId()              { return taxId; }
    public void setTaxId(String v)        { this.taxId = v; }

    public String getPhone()              { return phone; }
    public void setPhone(String v)        { this.phone = v; }

    public String getAddress()            { return address; }
    public void setAddress(String v)      { this.address = v; }

    public boolean isActive()             { return isActive; }
    public void setActive(boolean v)      { this.isActive = v; }

    public Timestamp getLastLogin()       { return lastLogin; }
    public void setLastLogin(Timestamp v) { this.lastLogin = v; }

    public Timestamp getCreatedAt()       { return createdAt; }
    public void setCreatedAt(Timestamp v) { this.createdAt = v; }

    public boolean isAdmin()        { return "ADMIN".equals(roleName); }
    public boolean isAccountant()   { return "ACCOUNTANT".equals(roleName); }
    public boolean isManager()      { return "MANAGER".equals(roleName); }
}
