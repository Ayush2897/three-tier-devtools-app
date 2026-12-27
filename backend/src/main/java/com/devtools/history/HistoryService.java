package com.devtools.history;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

@Service
public class HistoryService {
    private static final Logger log = LoggerFactory.getLogger(HistoryService.class);
    private static final int MAX_STORED_CHARS = 5000;

    private final HistoryRepository repository;
    private final TransactionTemplate tx;

    public HistoryService(HistoryRepository repository, PlatformTransactionManager txManager) {
        this.repository = repository;
        this.tx = new TransactionTemplate(txManager);
    }

    // Best effort: a database problem must never break a tool call.
    public void record(String tool, String input, String output) {
        try {
            tx.executeWithoutResult(status -> {
                repository.save(new HistoryEntry(tool, clip(input), clip(output)));
                repository.deleteOldEntries();
            });
        } catch (Exception e) {
            log.warn("Could not save history: {}", e.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public List<HistoryEntry> latest() {
        return repository.findTop20ByOrderByIdDesc();
    }

    @Transactional
    public void clear() {
        repository.deleteAllInBatch();
    }

    private static String clip(String s) {
        String v = s == null ? "" : s;
        return v.length() > MAX_STORED_CHARS ? v.substring(0, MAX_STORED_CHARS) + "…" : v;
    }
}
