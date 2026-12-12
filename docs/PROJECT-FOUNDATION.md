# Major Project Foundation — Smart Local Waste & Recycling

**Working title:** Smart Local Waste & Recycling: Smart Local Waste and Recycling Guide with Collection Tracker  
**Student / roll number:** [Fill in]  
**Faculty guide:** [Fill in]  
**Department / institution:** [Fill in]  
**Project approval:** Pending confirmation from assigned faculty guide.

## 1. Problem and proposed solution

Residents can find it difficult to identify a waste stream, know collection days, or locate a destination for special materials. Smart Local Waste & Recycling proposes a local, plain-language guide grouping item instructions, pickup schedules, drop-off information, and community reports. The application is an MVP prototype with illustrative data, not a validated city service.

## 2. Objectives

- Provide searchable guidance for common household waste.
- Present ward-based collection schedules and drop-off options.
- Allow residents to submit and support collection reports.
- Build an application with Java, Spring Boot, and a relational database.
- Evaluate correctness and usability using guide-approved local data and a documented plan.

## 3. Scope and limits

Implemented: five UI areas; 16 starter items; two illustrative wards; sample schedules; a live OpenStreetMap basemap with user-triggered location and nearby recycling lookup; database-backed reports; local H2 default and optional MySQL configuration.

Not implemented: verified municipal dataset, login, secure per-person quota, duplicate-vote prevention, moderation, official location directory or municipal integration, notifications, and image classifier. The OSM map and nearby search need an internet connection and may have incomplete listings; do not present community mapping as an official service.

## 4. System requirements

### Functional requirements
1. Select a ward.
2. Search an item and filter by category.
3. View destination, disposal steps, and context note.
4. View the selected ward's weekly collection plan.
5. View categorized drop-off details.
6. Submit a bounded report and upvote a report.
7. Persist reports in the configured database.

### Non-functional requirements
- Responsive phone and desktop layout.
- Plain-language content and accessible alternatives.
- Validate report fields and bound user-provided lengths.
- Keep secrets outside source control.
- Identify demo content to avoid reliance on unverified details.

## 5. Architecture and data

Native Android Java client → optional Spring Boot REST API → Spring Data JPA → H2 local database or configured MySQL. The Android client keeps its demo catalogue in the app and saves reports locally; it makes a best-effort report POST to the API. Schedule and drop-off fixtures are currently in the mobile client. See database/schema.sql for a MySQL schema sketch.

Main records: Ward, WasteItem, PickupSchedule, DropoffPoint, CommunityReport. The mobile client persists reports and reminder preferences using SharedPreferences. The Spring API persists CommunityReport; normalization of other records and an admin workflow are follow-up design work.

## 6. Methodology / lifecycle

Follow the department's stages: problem identification, requirement analysis, system design, implementation, testing, result analysis. Keep dated review notes. Replace illustrative local data only after finding authoritative references and getting guide feedback. Cite libraries, datasets, and external guidance. Do not claim evaluation results until testing and pilot work happen.

Suggested validation plan: API checks for invalid/valid reports and upvoting; search/category cases; ward schedule cases; responsive/keyboard review; consent-based usability walkthrough; comparison with current local authority instructions.

## 7. Results to collect

Add actual build/run details, five screen captures, test cases and outcomes, catalogue coverage, user feedback method and summary, known defects, and source validation dates. Do not invent participant counts, accuracy, time savings, or impact.

## 8. Report outline from department guide
1. Title page
2. Certificate (institution-approved wording/signatures)
3. Acknowledgement
4. Abstract
5. Table of contents
6. Introduction: context, problem, objectives, scope
7. Literature review: cited comparable work and verified guidance
8. System requirements: hardware/software, functional/non-functional
9. Methodology/design: lifecycle, architecture, ER/UML, flows, wireframes
10. Implementation details: stack, modules, API, database, decisions
11. Results/screenshots: reproducible evidence and actual testing
12. Conclusion and future scope
13. References

## 9. Future work

Verify a city data source; normalize core database entities; add review/moderation; prevent repeat votes and abuse; connect a map after validating coordinates/hours; add notifications with consent; consider an image classifier only with a suitable licensed dataset, per-category evaluation, and a low-confidence fallback.

## 10. Academic integrity

The supplied guide requires faculty approval, regular reviews, attribution, and original work. Cite datasets, libraries, public guidance, and borrowed diagrams. Add your own analysis, implementation evidence, and guide-approved details.
