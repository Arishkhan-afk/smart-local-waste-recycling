package in.smartwasterecycling.app;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReportRepository extends JpaRepository<CommunityReport, Long> {
    List<CommunityReport> findByWardIgnoreCaseOrderByCreatedAtDesc(String ward);
}
