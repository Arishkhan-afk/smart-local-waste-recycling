package in.smartwasterecycling.app;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.*;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;

@RestController
@RequestMapping("/api")
public class ApiController {
    private final ReportRepository reports;
    private final PickupRequestRepository pickups;
    @Value("${app.admin-token:}") private String adminToken;
    public ApiController(ReportRepository reports, PickupRequestRepository pickups){this.reports=reports;this.pickups=pickups;}

    record Ward(String id,String name,String city,String pickup){ }
    record WasteItem(String id,String name,String category,String bin,String instruction,String tip){ }
    record Schedule(String day,String stream,String window,String note){ }
    record Dropoff(String id,String name,String accepts,String address,String hours,String kind){ }
    record ReportRequest(@NotBlank @Size(max=40) String type,@NotBlank @Size(max=180) String location,
                         @NotBlank @Size(max=500) String note,@NotBlank @Size(max=60) String ward,
                         Double latitude, Double longitude, @Size(max=340000) String photoBase64){ }
    record PickupRequestBody(@NotBlank @Size(max=50) String type,@NotBlank @Size(max=180) String location,@NotBlank @Size(max=60) String ward){ }
    record PickupStatusBody(@NotBlank String status){ }
    @GetMapping("/health") Map<String,String> health(){return Map.of("status","ok","app","Smart Local Waste & Recycling");}
    @GetMapping("/wards") List<Ward> wards(){return List.of(
        new Ward("ward-14","Ward 14 · Talwandi","Kota (demo) ","Wet + dry · 7:30–9:00 AM"),
        new Ward("ward-12","Ward 12 · Mahaveer Nagar","Kota (demo)","Dry waste · 8:00–10:00 AM"));}
    @GetMapping("/items") List<WasteItem> items(@RequestParam(defaultValue="") String q,@RequestParam(defaultValue="All") String category){
        String query=q.toLowerCase(Locale.ROOT);
        return catalog().stream().filter(i->(query.isBlank() || (i.name()+i.instruction()+i.tip()).toLowerCase(Locale.ROOT).contains(query)))
            .filter(i->category.equalsIgnoreCase("All") || i.category().equalsIgnoreCase(category)).toList();}
    @GetMapping("/schedules") List<Schedule> schedules(@RequestParam(defaultValue="ward-14") String wardId){
        if(wardId.equals("ward-12")) return List.of(new Schedule("Monday","Dry","8:00–10:00 AM","Keep paper and containers dry."),new Schedule("Wednesday","Wet","8:00–10:00 AM","Use a covered kitchen container."),new Schedule("Friday","Dry","8:00–10:00 AM","Rinse containers; flatten cartons."),new Schedule("Sunday","Wet","8:00–10:00 AM","Local timings are demo data."));
        return List.of(new Schedule("Monday","Wet + dry","7:30–9:00 AM","Separate into two containers."),new Schedule("Tuesday","No regular pickup","—","Use a listed drop-off point for special waste."),new Schedule("Wednesday","Wet + dry","7:30–9:00 AM","Keep waste ready before the window."),new Schedule("Thursday","No regular pickup","—","Schedule shown is illustrative."),new Schedule("Friday","Wet + dry","7:30–9:00 AM","Keep paper and cardboard dry."),new Schedule("Saturday","No regular pickup","—","Check local notices."),new Schedule("Sunday","No regular pickup","—","Demo schedule only."));}
    @GetMapping("/dropoffs") List<Dropoff> dropoffs(){return List.of(
        new Dropoff("d1","Ward resource centre (demo)","Paper, clean plastic, metal","Community centre, Talwandi","9:00 AM–5:00 PM · demo","Dry recyclables"),
        new Dropoff("d2","E-waste collection desk (demo)","Small electronics, cables, batteries","Municipal service desk, Kota","10:00 AM–4:00 PM · demo","E-waste"),
        new Dropoff("d3","Local scrap dealer (verify first)","Cardboard, metal, selected plastics","Main market area · demo","Call ahead","Kabadiwala"));}
    @GetMapping("/reports") List<CommunityReport> getReports(@RequestParam(defaultValue="Ward 14 · Talwandi") String ward){return reports.findByWardIgnoreCaseOrderByCreatedAtDesc(ward);}
    @PostMapping("/reports") @ResponseStatus(HttpStatus.CREATED) CommunityReport create(@Valid @RequestBody ReportRequest r){return reports.save(new CommunityReport(r.type().trim(),r.location().trim(),r.note().trim(),r.ward().trim(),r.latitude(),r.longitude(),r.photoBase64()));}
    @PostMapping("/pickups") @ResponseStatus(HttpStatus.CREATED) PickupRequest createPickup(@Valid @RequestBody PickupRequestBody r){return pickups.save(new PickupRequest(r.type().trim(),r.location().trim(),r.ward().trim()));}
    @GetMapping("/pickups/{id}") PickupRequest getPickup(@PathVariable Long id){return pickups.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Pickup request not found"));}
    @PatchMapping("/pickups/{id}/status") PickupRequest updatePickupStatus(@PathVariable Long id,@RequestHeader(value="X-Admin-Token",required=false) String token,@Valid @RequestBody PickupStatusBody body){
        if(adminToken.isBlank()) throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,"Set app.admin-token before enabling status updates");
        if(token==null || !MessageDigest.isEqual(adminToken.getBytes(java.nio.charset.StandardCharsets.UTF_8),token.getBytes(java.nio.charset.StandardCharsets.UTF_8))) throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,"Invalid admin token");
        String status=body.status().trim(); if(!Set.of("Pending","In Progress","Completed").contains(status)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST,"Unsupported pickup status");
        var request=pickups.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Pickup request not found")); request.setStatus(status); return pickups.save(request);
    }
    @PostMapping("/reports/{id}/upvote") CommunityReport upvote(@PathVariable Long id){var report=reports.findById(id).orElseThrow(()->new ResponseStatusException(HttpStatus.NOT_FOUND,"Report not found")); report.addUpvote(); return reports.save(report);}

    private List<WasteItem> catalog(){return List.of(
        new WasteItem("i1","Fruit and vegetable scraps","Wet","Green bin","Put loose food scraps in the wet-waste container.","Avoid mixing plastic wrappers."),
        new WasteItem("i2","Tea leaves and coffee grounds","Wet","Green bin","Drain excess liquid before disposal.","Remove tea-bag staples where possible."),
        new WasteItem("i3","Greasy pizza box","Confusing","Split if possible","Recycle clean, dry cardboard; put greasy sections with wet waste where accepted.","Local rules differ. Ask your municipality if unsure."),
        new WasteItem("i4","Clean cardboard box","Dry","Blue/dry bin","Flatten and keep it dry.","Remove tape and food residue."),
        new WasteItem("i5","Newspaper","Dry","Blue/dry bin","Bundle clean, dry paper.","Keep away from wet waste."),
        new WasteItem("i6","Glass bottle","Dry","Blue/dry bin","Rinse and place in the designated container.","Wrap broken glass and follow local safety rules."),
        new WasteItem("i7","PET water bottle","Dry","Blue/dry bin","Empty, rinse and flatten if your local collector accepts it.","Keep the cap separate if required locally."),
        new WasteItem("i8","Multilayer snack packet","Confusing","Check local collection","Most curbside programs do not accept multilayer packets.","Use a verified take-back point if available."),
        new WasteItem("i9","AA battery","Hazardous","Special collection","Tape terminals and take to a battery collection point.","Do not put loose batteries in household bins."),
        new WasteItem("i10","Broken CFL bulb","Hazardous","Special collection","Avoid breaking it; take it to an authorised collection point.","If broken, ventilate and follow local public-health guidance."),
        new WasteItem("i11","Mobile phone","E-waste","E-waste point","Use an authorised e-waste collection or take-back service.","Remove personal data before handing it over."),
        new WasteItem("i12","Used cooking oil","Special","Check local collection","Store cooled oil in a sealed container and use a local collection service.","Do not pour oil down the drain."),
        new WasteItem("i13","Medicine blister pack","Confusing","Check local collection","Ask a pharmacy or local authority about accepted collection routes.","Do not flush medicines."),
        new WasteItem("i14","Cotton cloth","Special","Reuse / textile collection","Reuse, donate, or find a textile collection point.","Do not assume it belongs in paper/plastic recycling."),
        new WasteItem("i15","Disposable diaper","Reject","Wrapped residual waste","Wrap and put in residual waste according to local rules.","Not recyclable in standard household collection."),
        new WasteItem("i16","Aluminium can","Dry","Blue/dry bin","Empty and rinse before collection.","Keep it separate from food waste."));}
}
