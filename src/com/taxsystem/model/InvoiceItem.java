package com.taxsystem.model;

import java.math.BigDecimal;

public class InvoiceItem {
    private int id;
    private int invoiceId;
    private String description;
    private BigDecimal quantity    = BigDecimal.ONE;
    private BigDecimal unitPrice   = BigDecimal.ZERO;
    private int taxCategoryId;
    private String taxCategoryName;
    private BigDecimal taxRate     = BigDecimal.ZERO;
    private BigDecimal taxAmount   = BigDecimal.ZERO;
    private BigDecimal lineTotal   = BigDecimal.ZERO;

    public InvoiceItem() {}

    public int getId()                          { return id; }
    public void setId(int v)                    { this.id = v; }

    public int getInvoiceId()                   { return invoiceId; }
    public void setInvoiceId(int v)             { this.invoiceId = v; }

    public String getDescription()              { return description; }
    public void setDescription(String v)        { this.description = v; }

    public BigDecimal getQuantity()             { return quantity; }
    public void setQuantity(BigDecimal v)       { this.quantity = v; }

    public BigDecimal getUnitPrice()            { return unitPrice; }
    public void setUnitPrice(BigDecimal v)      { this.unitPrice = v; }

    public int getTaxCategoryId()               { return taxCategoryId; }
    public void setTaxCategoryId(int v)         { this.taxCategoryId = v; }

    public String getTaxCategoryName()          { return taxCategoryName; }
    public void setTaxCategoryName(String v)    { this.taxCategoryName = v; }

    public BigDecimal getTaxRate()              { return taxRate; }
    public void setTaxRate(BigDecimal v)        { this.taxRate = v; }

    public BigDecimal getTaxAmount()            { return taxAmount; }
    public void setTaxAmount(BigDecimal v)      { this.taxAmount = v; }

    public BigDecimal getLineTotal()            { return lineTotal; }
    public void setLineTotal(BigDecimal v)      { this.lineTotal = v; }

    /** Recalculates tax and line total based on qty, price, rate. */
    public void calculate() {
        BigDecimal base    = quantity.multiply(unitPrice);
        BigDecimal taxFrac = taxRate.divide(new BigDecimal("100"));
        this.taxAmount  = base.multiply(taxFrac).setScale(2, java.math.RoundingMode.HALF_UP);
        this.lineTotal  = base.add(taxAmount).setScale(2, java.math.RoundingMode.HALF_UP);
    }
}
