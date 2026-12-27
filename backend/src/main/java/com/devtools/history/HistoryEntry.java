package com.devtools.history;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "history")
public class HistoryEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String tool;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String input;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String output;

    @Column(name = "created_at", nullable = false)
    private Instant createdAt = Instant.now();

    protected HistoryEntry() {}

    public HistoryEntry(String tool, String input, String output) {
        this.tool = tool;
        this.input = input;
        this.output = output;
    }

    public Long getId() { return id; }
    public String getTool() { return tool; }
    public String getInput() { return input; }
    public String getOutput() { return output; }
    public Instant getCreatedAt() { return createdAt; }
}
