package com.taxsystem.model;

import java.sql.Timestamp;

public class Client {
    private int id;
    private int userId;
    private String companyName;
    private String contactName;
    private String email;
    private String phone;
    private String address;
    private String taxId;
    private String gstNumber;
    private String panNumber;
    private boolean isActive;
    private Timestamp createdAt;

    public Client() {}

    public int getId()                     { return id; }
    public void setId(int v)               { this.id = v; }

    public int getUserId()                 { return userId; }
    public void setUserId(int v)           { this.userId = v; }

    public String getCompanyName()         { return companyName; }
    public void setCompanyName(String v)   { this.companyName = v; }

    public String getContactName()         { return contactName; }
    public void setContactName(String v)   { this.contactName = v; }

    public String getEmail()               { return email; }
    public void setEmail(String v)         { this.email = v; }

    public String getPhone()               { return phone; }
    public void setPhone(String v)         { this.phone = v; }

    public String getAddress()             { return address; }
    public void setAddress(String v)       { this.address = v; }

    public String getTaxId()               { return taxId; }
    public void setTaxId(String v)         { this.taxId = v; }

    public String getGstNumber()           { return gstNumber; }
    public void setGstNumber(String v)     { this.gstNumber = v; }

    public String getPanNumber()           { return panNumber; }
    public void setPanNumber(String v)     { this.panNumber = v; }

    public boolean isActive()              { return isActive; }
    public void setActive(boolean v)       { this.isActive = v; }

    public Timestamp getCreatedAt()        { return createdAt; }
    public void setCreatedAt(Timestamp v)  { this.createdAt = v; }
}
