package in.smartwasterecycling.app;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "pickup_requests")
public class PickupRequest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=50) private String type;
    @Column(nullable=false, length=180) private String location;
    @Column(nullable=false, length=60) private String ward;
    @Column(nullable=false, length=20) private String status;
    @Column(nullable=false) private Instant createdAt;

    protected PickupRequest() {}
    public PickupRequest(String type, String location, String ward) {
        this.type=type; this.location=location; this.ward=ward;
        this.status="Pending"; this.createdAt=Instant.now();
    }
    public Long getId(){return id;} public String getType(){return type;}
    public String getLocation(){return location;} public String getWard(){return ward;}
    public String getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
    public void setStatus(String status){this.status=status;}
}
