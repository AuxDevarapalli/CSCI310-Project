package com.team04.splitsmart.viewmodel;

import com.team04.splitsmart.model.Receipt;

/**
 * One receipt photo on the expense form (Project 2.5): either already stored with the expense
 * ({@link #isSaved()}) or picked on this form and waiting for Save.
 */
public class ReceiptDraft {
    private final String key;
    private final Receipt receipt;

    public ReceiptDraft(String key, Receipt receipt) {
        this.key = key;
        this.receipt = receipt;
    }

    /** Stable id for this row while the form is open (the receipt id once saved). */
    public String getKey() {
        return key;
    }

    public Receipt getReceipt() {
        return receipt;
    }

    public boolean isSaved() {
        return receipt.getId() != null;
    }
}
