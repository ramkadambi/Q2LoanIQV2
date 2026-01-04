package com.bank.loaniq.middleware.translation.loaniq;

/**
 * Data model for Loan IQ canonical format message.
 * 
 * Represents the parsed structure of a Loan IQ message.
 */
public class LoanIqMessage {
    
    private String loanId;
    private String transactionType; // REPAYMENT, DRAWDOWN, etc.
    private String amount;
    private String currency;
    private String accountNumber;
    private String beneficiaryAccount;
    private String beneficiaryName;
    private String instructionId;
    private String valueDate;
    private String rawPayload; // Original payload
    
    // Getters and Setters
    public String getLoanId() {
        return loanId;
    }
    
    public void setLoanId(String loanId) {
        this.loanId = loanId;
    }
    
    public String getTransactionType() {
        return transactionType;
    }
    
    public void setTransactionType(String transactionType) {
        this.transactionType = transactionType;
    }
    
    public String getAmount() {
        return amount;
    }
    
    public void setAmount(String amount) {
        this.amount = amount;
    }
    
    public String getCurrency() {
        return currency;
    }
    
    public void setCurrency(String currency) {
        this.currency = currency;
    }
    
    public String getAccountNumber() {
        return accountNumber;
    }
    
    public void setAccountNumber(String accountNumber) {
        this.accountNumber = accountNumber;
    }
    
    public String getBeneficiaryAccount() {
        return beneficiaryAccount;
    }
    
    public void setBeneficiaryAccount(String beneficiaryAccount) {
        this.beneficiaryAccount = beneficiaryAccount;
    }
    
    public String getBeneficiaryName() {
        return beneficiaryName;
    }
    
    public void setBeneficiaryName(String beneficiaryName) {
        this.beneficiaryName = beneficiaryName;
    }
    
    public String getInstructionId() {
        return instructionId;
    }
    
    public void setInstructionId(String instructionId) {
        this.instructionId = instructionId;
    }
    
    public String getValueDate() {
        return valueDate;
    }
    
    public void setValueDate(String valueDate) {
        this.valueDate = valueDate;
    }
    
    public String getRawPayload() {
        return rawPayload;
    }
    
    public void setRawPayload(String rawPayload) {
        this.rawPayload = rawPayload;
    }
}

