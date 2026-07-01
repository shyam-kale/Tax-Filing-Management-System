package com.taxsystem.model;

import java.math.BigDecimal;
import java.sql.Date;
import java.sql.Timestamp;
import java.util.ArrayList;
import java.util.List;

public class Invoice {
    private int id;
    private String invoiceNumber;
    private int userId;
    private int clientId;
    private String clientName;
    private Date invoiceDate;
    private Date dueDate;
    private BigDecimal subtotal      = BigDecimal.ZERO;
    private BigDecimal taxAmount     = BigDecimal.ZERO;
    private BigDecimal discountAmount = BigDecimal.ZERO;
    private BigDecimal totalAmount   = BigDecimal.ZERO;
    private String status;
    private String notes;
    private Timestamp createdAt;
    private List<InvoiceItem> items  = new ArrayList<>();

    public Invoice() {}

    // Getters & Setters
    public int getId()                         { return id; }
    public void setId(int v)                   { this.id = v; }

    public String getInvoiceNumber()           { return invoiceNumber; }
    public void setInvoiceNumber(String v)     { this.invoiceNumber = v; }

    public int getUserId()                     { return userId; }
    public void setUserId(int v)               { this.userId = v; }

    public int getClientId()                   { return clientId; }
    public void setClientId(int v)             { this.clientId = v; }

    public String getClientName()              { return clientName; }
    public void setClientName(String v)        { this.clientName = v; }

    public Date getInvoiceDate()               { return invoiceDate; }
    public void setInvoiceDate(Date v)         { this.invoiceDate = v; }

    public Date getDueDate()                   { return dueDate; }
    public void setDueDate(Date v)             { this.dueDate = v; }

    public BigDecimal getSubtotal()            { return subtotal; }
    public void setSubtotal(BigDecimal v)      { this.subtotal = v; }

    public BigDecimal getTaxAmount()           { return taxAmount; }
    public void setTaxAmount(BigDecimal v)     { this.taxAmount = v; }

    public BigDecimal getDiscountAmount()      { return discountAmount; }
    public void setDiscountAmount(BigDecimal v){ this.discountAmount = v; }

    public BigDecimal getTotalAmount()         { return totalAmount; }
    public void setTotalAmount(BigDecimal v)   { this.totalAmount = v; }

    public String getStatus()                  { return status; }
    public void setStatus(String v)            { this.status = v; }

    public String getNotes()                   { return notes; }
    public void setNotes(String v)             { this.notes = v; }

    public Timestamp getCreatedAt()            { return createdAt; }
    public void setCreatedAt(Timestamp v)      { this.createdAt = v; }

    public List<InvoiceItem> getItems()        { return items; }
    public void setItems(List<InvoiceItem> v)  { this.items = v; }
}
