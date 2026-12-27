package com.devtools.controller;

import com.devtools.history.HistoryEntry;
import com.devtools.history.HistoryService;
import com.devtools.model.Dtos.*;
import com.devtools.service.SubnetService;
import com.devtools.service.ToolService;
import jakarta.validation.Valid;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ToolController {
    public record HistoryItem(Long id, String tool, String input, String output, Instant createdAt) {
        static HistoryItem from(HistoryEntry e) {
            return new HistoryItem(e.getId(), e.getTool(), e.getInput(), e.getOutput(), e.getCreatedAt());
        }
    }

    private final ToolService tools;
    private final SubnetService subnets;
    private final HistoryService history;

    public ToolController(ToolService tools, SubnetService subnets, HistoryService history) {
        this.tools = tools;
        this.subnets = subnets;
        this.history = history;
    }

    @GetMapping("/health")
    public Map<String, String> health() {
        return Map.of("status", "ok");
    }

    @PostMapping("/json")
    public TextResponse json(@Valid @RequestBody JsonRequest r) {
        String out = tools.formatJson(r.input(), r.indent(), Boolean.TRUE.equals(r.minify()), Boolean.TRUE.equals(r.sortKeys()));
        history.record("json", r.input(), out);
        return new TextResponse(out);
    }

    @PostMapping("/base64")
    public TextResponse base64(@Valid @RequestBody TextRequest r) {
        String out = tools.base64(r.input(), r.mode(), Boolean.TRUE.equals(r.urlSafe()));
        history.record("base64", r.input(), out);
        return new TextResponse(out);
    }

    @PostMapping("/url")
    public TextResponse url(@Valid @RequestBody TextRequest r) {
        String out = tools.url(r.input(), r.mode());
        history.record("url", r.input(), out);
        return new TextResponse(out);
    }

    @PostMapping("/hash")
    public TextResponse hash(@Valid @RequestBody HashRequest r) {
        String out = tools.hash(r.input(), r.algorithm());
        history.record("hash", r.input(), out);
        return new TextResponse(out);
    }

    @PostMapping("/subnet")
    public SubnetResult subnet(@Valid @RequestBody SubnetRequest r) {
        SubnetResult result = subnets.calculate(r.cidr(), r.newPrefix());
        String input = r.cidr() + (r.newPrefix() != null ? " -> /" + r.newPrefix() : "");
        history.record("subnet", input,
                result.network() + "-" + result.broadcast() + " (" + result.usableHosts() + " usable hosts)");
        return result;
    }

    @PostMapping("/jwt")
    public JwtResult jwt(@Valid @RequestBody JwtRequest r) {
        JwtResult result = tools.decodeJwt(r.token());
        history.record("jwt", r.token(), String.valueOf(result.payload()));
        return result;
    }

    @PostMapping("/uuid")
    public TextResponse uuid(@RequestBody(required = false) UuidRequest r) {
        Integer count = r == null ? null : r.count();
        String out = tools.uuids(count);
        history.record("uuid", "count=" + (count == null ? 1 : count), out);
        return new TextResponse(out);
    }

    @PostMapping("/timestamp")
    public TimestampResult timestamp(@RequestBody(required = false) TimestampRequest r) {
        String value = r == null ? null : r.value();
        TimestampResult result = tools.timestamp(value);
        history.record("timestamp", value == null || value.isBlank() ? "now" : value, result.iso());
        return result;
    }

    @GetMapping("/history")
    public List<HistoryItem> history() {
        return history.latest().stream().map(HistoryItem::from).toList();
    }

    @DeleteMapping("/history")
    public ResponseEntity<Void> clearHistory() {
        history.clear();
        return ResponseEntity.noContent().build();
    }
}
