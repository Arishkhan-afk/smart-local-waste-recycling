# Project report outline and implementation record

Use this file as a writing guide for the major-project report. Replace bracketed details with the student's actual information, cite sources in the format required by the department, and report only observed results.

## Title
Smart Local Waste & Recycling

## Suggested chapters

1. **Introduction:** local waste segregation and recycling problem; project objectives and scope.
2. **Literature and existing systems:** cited local/national guidance, related waste apps, limitations.
3. **Requirements and analysis:** user roles, functional requirements, non-functional requirements, constraints.
4. **Design:** mobile/backend architecture, screen flows, permission/data flows, UML/context/database diagrams.
5. **Implementation:** Android Java client, Spring Boot REST API, H2/MySQL persistence, ML Kit image-label prototype, OpenStreetMap integration.
6. **Testing and results:** devices/API/builds tested, test cases and outcomes, screenshots, model-label examples, limitations.
7. **Conclusion and future scope:** locally verified data, waste-specific model, municipal integration, secured public service.

## Implemented prototype scope

- Android app (Java) with Overview, Lookup, Schedule, Drop-offs and Reports sections.
- 50 English/Hindi workbook starter disposal records.
- General on-device image labeling with confidence values and a limited label-to-waste-category mapping.
- Sample timetable, local reminder, OpenStreetMap-based map/search, five workbook-listed unverified facilities.
- Local reports with optional photo/GPS, plus best-effort Spring API sync.
- Local pickup-request history, server request submission and status refresh; server status changes require an operator token.
- Spring Boot endpoints and JPA/H2 or optional MySQL persistence for reports/pickup requests.

## Known limits to state honestly

- Workbook disposal entries and all listed centres have not been verified by municipal authorities. Sample timetables are not service guarantees.
- ML Kit base image labeling is general-purpose and is not a custom waste-material classifier. Label-to-category matching is heuristic and may be wrong.
- OpenStreetMap/Overpass public data can be incomplete or unavailable.
- Backend prototype has no end-user login or production operations/security. Keep it on a trusted development setup.
- Avoid copying raw personal participant survey/contact rows into the report or repository without explicit consent and an approved data-handling basis; aggregate findings only where appropriate.

## Student details

- Student/team: [Fill in]
- Institution/department: [Fill in]
- Project guide: [Fill in]
- Project period: [Fill in]
- Approval/progress dates: [Fill in]

## Evidence to add

Add actual emulator/phone screenshots, build/device details, API examples, test observations, source citations and stakeholder validation records. Do not fabricate test results or claim Play Store readiness.
