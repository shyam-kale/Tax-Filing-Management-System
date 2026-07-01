package com.taxsystem.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;

public class Payment {
    private int id;
    private String paymentNumber;
    private int userId;
    private Integer invoiceId;
    private String invoiceNumber;
    private Integer taxReturnId;
    private BigDecimal amount = BigDecimal.ZERO;
    private Date paymentDate;
    private String paymentMethod;
    private String referenceNumber;
    private String status;
    private String notes;
    private Timestamp createdAt;

    public Payment() {}

    public int getId()                        { return id; }
    public void setId(int v)                  { this.id = v; }

    public String getPaymentNumber()          { return paymentNumber; }
    public void setPaymentNumber(String v)    { this.paymentNumber = v; }

    public int getUserId()                    { return userId; }
    public void setUserId(int v)              { this.userId = v; }

    public Integer getInvoiceId()             { return invoiceId; }
    public void setInvoiceId(Integer v)       { this.invoiceId = v; }

    public String getInvoiceNumber()          { return invoiceNumber; }
    public void setInvoiceNumber(String v)    { this.invoiceNumber = v; }

    public Integer getTaxReturnId()           { return taxReturnId; }
    public void setTaxReturnId(Integer v)     { this.taxReturnId = v; }

    public BigDecimal getAmount()             { return amount; }
    public void setAmount(BigDecimal v)       { this.amount = v; }

    public Date getPaymentDate()              { return paymentDate; }
    public void setPaymentDate(Date v)        { this.paymentDate = v; }

    public String getPaymentMethod()          { return paymentMethod; }
    public void setPaymentMethod(String v)    { this.paymentMethod = v; }

    public String getReferenceNumber()        { return referenceNumber; }
    public void setReferenceNumber(String v)  { this.referenceNumber = v; }

    public String getStatus()                 { return status; }
    public void setStatus(String v)           { this.status = v; }

    public String getNotes()                  { return notes; }
    public void setNotes(String v)            { this.notes = v; }

    public Timestamp getCreatedAt()           { return createdAt; }
    public void setCreatedAt(Timestamp v)     { this.createdAt = v; }
}
