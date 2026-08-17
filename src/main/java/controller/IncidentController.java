package controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import service.IncidentETLService;

import java.util.Map;

@RestController
@RequestMapping("/api/etl")
@RequiredArgsConstructor
public class IncidentController {

    private final IncidentETLService incidentETLService;

    @PostMapping("/process")
    public ResponseEntity<IncidentReport> process(@RequestBody Map<String, String> body) {
        return ResponseEntity.ok(incidentETLService.processReport(body.get("message")));
    }
}