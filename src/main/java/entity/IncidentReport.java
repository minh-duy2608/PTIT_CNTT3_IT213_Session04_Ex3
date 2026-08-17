package entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "incident_reports")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class IncidentReport {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String orderCode;

    @Column(nullable = false)
    private String licensePlate;

    private String incidentType;

    @Column(nullable = false)
    private String urgency;
}