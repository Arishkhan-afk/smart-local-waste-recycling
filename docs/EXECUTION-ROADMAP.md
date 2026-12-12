# Smart Local Waste & Recycling execution roadmap

The supplied plan uses a roughly 13-week, six-phase sequence. The current repository is an MVP foundation for the design and core-app stages; the later deliverables below are targets, not results already achieved.

| Phase | Timing in supplied plan | Work and evidence |
| --- | --- | --- |
| Research and scoping | Weeks 1–2 | Select one approved pilot ward; verify local rules, collection days and drop-offs; interview 15–20 residents and 2–3 waste collectors with guide approval; identify 50 confusing items; maintain a sourced raw-data sheet. |
| Data and design | Weeks 3–4 | Expand a normalized, sourced catalogue toward 200+ items; design the item/category/disposal/drop-off relationships; verify mapped sites; complete Figma wireframes and a clickable prototype for home, search, schedule, map and report. |
| Core app build | Weeks 5–8 | Complete the text lookup, schedule, drop-off and report MVP; connect the chosen database; add report limits, moderation/admin review and map behavior; document internal functional checks. This source repo currently provides an initial implementation with demo fixtures. |
| AI photo classifier | Weeks 9–10 | Only after the text guide is working: select and cite appropriately licensed TrashNet/TACO data, inspect class coverage, train/convert a MobileNet or EfficientNet model for TensorFlow Lite, compare against a held-out set, show confidence, allow correction, and return to text search when confidence is low. The plan's 80%+ goal must be measured; it is not a result of this repo. |
| Community features and pilot | Weeks 11–12 | Pilot with consent in the approved ward, moderate reports, monitor bugs and usage, collect feedback, and record actual metrics. The plan lists targets of 100+ active users and 30+ reports; treat these as targets, never as claimed outcomes. |
| Impact report and scale | Week 13 onward | Summarize actual users, reports, common searches and issue locations; meet a municipal body, NGO or recycler; record a letter of interest or meeting only if it happens; fix pilot issues and prepare a city-by-city data template. |

## Risks highlighted by the supplied plan

- **No official data feed:** begin with manually verified authority/NGO sources and request an official feed. Record each source and verification date.
- **Classifier errors:** show confidence, provide “not sure — search,” accept corrections, and use a fallback for low confidence.
- **Spam or fake reports:** future work includes sign-in, a daily report limit, moderation and support votes. The current app has upvotes, but does not implement sign-in, quota enforcement, or reliable distinct-user voting.
- **Changing schedules:** provide a wrong-information report path and review updates regularly. This initial app does not yet include a dedicated schedule-correction endpoint.

## Suggested stack from the plan and current choice

The execution plan suggests Flutter/React Native or a PWA, Supabase/Firebase, OpenStreetMap/Leaflet or Google Maps, TensorFlow Lite with MobileNet/EfficientNet, and free-tier hosting for a pilot. The chosen implementation uses a native Java Android client with a Spring Boot API, H2 for local backend startup, and an optional MySQL profile. The Android app keeps reports locally and sends best-effort report submissions to the API. Its drop-off screen now has a live OpenStreetMap basemap and opt-in device location; nearby facilities depend on Overpass availability and OpenStreetMap coverage. Hosted backend deployment and TensorFlow Lite remain future work.

## Immediate next project decisions

1. Confirm the topic and pilot ward with the assigned guide.
2. Ask the guide whether Spring Boot + relational storage is acceptable under the execution plan.
3. Replace demo content with verified, cited ward data and maintain a verification date.
4. Collect requirement interviews only after the guide approves the questions and method.
5. Capture the Figma-ready screen board and obtain guide feedback before expanding implementation.
