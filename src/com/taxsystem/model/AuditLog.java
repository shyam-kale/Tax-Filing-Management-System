package com.taxsystem.model;

import java.sql.Timestamp;

public class AuditLog {
    private long id;
    private Integer userId;
    private String username;
    private String action;
    private String tableName;
    private String recordId;
    private String oldValues;
    private String newValues;
    private String ipAddress;
    private Timestamp timestamp;

    public AuditLog() {}

    public long getId()                    { return id; }
    public void setId(long v)              { this.id = v; }

    public Integer getUserId()             { return userId; }
    public void setUserId(Integer v)       { this.userId = v; }

    public String getUsername()            { return username; }
    public void setUsername(String v)      { this.username = v; }

    public String getAction()              { return action; }
    public void setAction(String v)        { this.action = v; }

    public String getTableName()           { return tableName; }
    public void setTableName(String v)     { this.tableName = v; }

    public String getRecordId()            { return recordId; }
    public void setRecordId(String v)      { this.recordId = v; }

    public String getOldValues()           { return oldValues; }
    public void setOldValues(String v)     { this.oldValues = v; }

    public String getNewValues()           { return newValues; }
    public void setNewValues(String v)     { this.newValues = v; }

    public String getIpAddress()           { return ipAddress; }
    public void setIpAddress(String v)     { this.ipAddress = v; }

    public Timestamp getTimestamp()        { return timestamp; }
    public void setTimestamp(Timestamp v)  { this.timestamp = v; }
}
