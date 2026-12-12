package in.smartwasterecycling.app;

import jakarta.persistence.*;
import java.time.Instant;
import com.fasterxml.jackson.annotation.JsonIgnore;

@Entity
@Table(name = "community_reports")
public class CommunityReport {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
    @Column(nullable=false, length=40) private String type;
    @Column(nullable=false, length=180) private String location;
    @Column(nullable=false, length=500) private String note;
    @Column(nullable=false, length=60) private String ward;
    @Column(nullable=false) private int upvotes;
    @Column(nullable=false, length=20) private String status;
    @Column(nullable=false) private Instant createdAt;
    private Double latitude;
    private Double longitude;
    @Lob @JsonIgnore private String photoBase64;

    protected CommunityReport() {}
    public CommunityReport(String type, String location, String note, String ward) {
        this.type=type; this.location=location; this.note=note; this.ward=ward;
        this.upvotes=0; this.status="Open"; this.createdAt=Instant.now();
    }
    public CommunityReport(String type, String location, String note, String ward, Double latitude, Double longitude, String photoBase64) {
        this(type,location,note,ward); this.latitude=latitude; this.longitude=longitude;
        this.photoBase64=photoBase64 == null || photoBase64.isBlank() ? null : photoBase64;
    }
    public Long getId(){return id;} public String getType(){return type;}
    public String getLocation(){return location;} public String getNote(){return note;}
    public String getWard(){return ward;} public int getUpvotes(){return upvotes;}
    public String getStatus(){return status;} public Instant getCreatedAt(){return createdAt;}
    public Double getLatitude(){return latitude;} public Double getLongitude(){return longitude;}
    public void addUpvote(){upvotes++; if(upvotes>=5) status="Needs review";}
}
