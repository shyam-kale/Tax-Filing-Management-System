package com.taxsystem.model;

import java.math.BigDecimal;
import java.sql.Timestamp;

public class TaxReturn {
    private int id;
    private String returnNumber;
    private int userId;
    private int periodId;
    private String periodName;
    private BigDecimal totalIncome    = BigDecimal.ZERO;
    private BigDecimal totalExpenses  = BigDecimal.ZERO;
    private BigDecimal taxableIncome  = BigDecimal.ZERO;
    private BigDecimal taxLiability   = BigDecimal.ZERO;
    private BigDecimal taxPaid        = BigDecimal.ZERO;
    private BigDecimal taxDue         = BigDecimal.ZERO;
    private String status;
    private Timestamp submissionDate;
    private String notes;
    private Timestamp createdAt;

    public TaxReturn() {}

    public int getId()                           { return id; }
    public void setId(int v)                     { this.id = v; }

    public String getReturnNumber()              { return returnNumber; }
    public void setReturnNumber(String v)        { this.returnNumber = v; }

    public int getUserId()                       { return userId; }
    public void setUserId(int v)                 { this.userId = v; }

    public int getPeriodId()                     { return periodId; }
    public void setPeriodId(int v)               { this.periodId = v; }

    public String getPeriodName()                { return periodName; }
    public void setPeriodName(String v)          { this.periodName = v; }

    public BigDecimal getTotalIncome()           { return totalIncome; }
    public void setTotalIncome(BigDecimal v)     { this.totalIncome = v; }

    public BigDecimal getTotalExpenses()         { return totalExpenses; }
    public void setTotalExpenses(BigDecimal v)   { this.totalExpenses = v; }

    public BigDecimal getTaxableIncome()         { return taxableIncome; }
    public void setTaxableIncome(BigDecimal v)   { this.taxableIncome = v; }

    public BigDecimal getTaxLiability()          { return taxLiability; }
    public void setTaxLiability(BigDecimal v)    { this.taxLiability = v; }

    public BigDecimal getTaxPaid()               { return taxPaid; }
    public void setTaxPaid(BigDecimal v)         { this.taxPaid = v; }

    public BigDecimal getTaxDue()                { return taxDue; }
    public void setTaxDue(BigDecimal v)          { this.taxDue = v; }

    public String getStatus()                    { return status; }
    public void setStatus(String v)              { this.status = v; }

    public Timestamp getSubmissionDate()         { return submissionDate; }
    public void setSubmissionDate(Timestamp v)   { this.submissionDate = v; }

    public String getNotes()                     { return notes; }
    public void setNotes(String v)               { this.notes = v; }

    public Timestamp getCreatedAt()              { return createdAt; }
    public void setCreatedAt(Timestamp v)        { this.createdAt = v; }
}
