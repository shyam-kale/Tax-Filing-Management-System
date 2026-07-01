package com.taxsystem.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

public class Expense {
    private int id;
    private int userId;
    private int categoryId;
    private String categoryName;
    private String description;
    private BigDecimal amount    = BigDecimal.ZERO;
    private BigDecimal taxAmount = BigDecimal.ZERO;
    private Date expenseDate;
    private String referenceNumber;
    private boolean isApproved;
    private Timestamp createdAt;

    public Expense() {}

    public int getId()                        { return id; }
    public void setId(int v)                  { this.id = v; }

    public int getUserId()                    { return userId; }
    public void setUserId(int v)              { this.userId = v; }

    public int getCategoryId()                { return categoryId; }
    public void setCategoryId(int v)          { this.categoryId = v; }

    public String getCategoryName()           { return categoryName; }
    public void setCategoryName(String v)     { this.categoryName = v; }

    public String getDescription()            { return description; }
    public void setDescription(String v)      { this.description = v; }

    public BigDecimal getAmount()             { return amount; }
    public void setAmount(BigDecimal v)       { this.amount = v; }

    public BigDecimal getTaxAmount()          { return taxAmount; }
    public void setTaxAmount(BigDecimal v)    { this.taxAmount = v; }

    public Date getExpenseDate()              { return expenseDate; }
    public void setExpenseDate(Date v)        { this.expenseDate = v; }

    public String getReferenceNumber()        { return referenceNumber; }
    public void setReferenceNumber(String v)  { this.referenceNumber = v; }

    public boolean isApproved()               { return isApproved; }
    public void setApproved(boolean v)        { this.isApproved = v; }

    public Timestamp getCreatedAt()           { return createdAt; }
    public void setCreatedAt(Timestamp v)     { this.createdAt = v; }
}
