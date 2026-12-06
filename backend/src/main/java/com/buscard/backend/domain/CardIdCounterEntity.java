package com.buscard.backend.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Số thứ tự mã thẻ đã cấp cuối cùng trong một năm phát hành (xem {@code CardIds}). */
@Entity
@Table(name = "card_id_counters")
public class CardIdCounterEntity {

    @Id
    @Column(name = "issue_year")
    private int year;

    @Column(name = "last_sequence", nullable = false)
    private int lastSequence;

    protected CardIdCounterEntity() {
    }

    public CardIdCounterEntity(int year, int lastSequence) {
        this.year = year;
        this.lastSequence = lastSequence;
    }

    public int getYear() {
        return year;
    }

    public int getLastSequence() {
        return lastSequence;
    }

    public void setLastSequence(int lastSequence) {
        this.lastSequence = lastSequence;
    }
}
