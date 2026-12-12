# Smart Local Waste & Recycling UI/UX blueprints

## Design intent

A calm municipal information service: warm off-white background, forest-green actions, white cards, thin muted borders, and plain-language instructions. The native app adapts to phones. Its information hierarchy is implemented in the Android Activity.

Reference tokens: mobile viewport 390 × 844 px; 16 px side margins; 4-column base grid; 8/12/16/24 px spacing; 12 px card radius; primary #1B4332; canvas #F5F6F2; card #FFFFFF; divider #E1E6DF; primary text #18221C.

## Frame 01 — Overview
1. App bar: Smart Local Waste & Recycling, selected ward, demo marker.
2. Primary action: item search.
3. Next collection card: stream/window and device-only reminder preference.
4. Four commonly confusing item quick links.
5. Area shortcuts: schedule, drop-offs, reports.
6. Persistent navigation to five areas.

## Frame 02 — Waste lookup
1. Heading and search field.
2. Filter chips for waste categories.
3. Result card: category, destination, steps, local note.
4. Photo assist is marked planned; it does not upload or classify.
5. Empty state when no item matches.

## Frame 03 — Collection days
1. Ward and sample timetable context.
2. One row per weekday: stream, time, preparation note.
3. Replace demo times with verified local data.
4. No live council feed is claimed.

## Frame 04 — Drop-off points
1. OpenStreetMap basemap with the user's approximate position after they choose to share location.
2. Nearby recycling points are queried from OpenStreetMap's Overpass service and shown as map markers and a text list.
3. Coverage and service availability vary; confirm a site's address, materials, and hours before travelling. A second public Overpass endpoint is used if the first does not respond.
4. Location is requested only after the user taps the location button; coordinates are sent for the nearby search and are not stored by the app.

## Frame 05 — Community reports
1. Issue type, landmark, concise description.
2. Field limits and instruction to avoid personal data.
3. Ward feed with status and upvote action.
4. Local database confirmation; nothing is sent to a council.
5. Five support votes sets “Needs review”; this is not official verification.

## Navigation and accessibility

Overview links to lookup, schedule, drop-offs or reports. Selecting an item opens a prefilled search. Ward changes reload ward content. The Android reminder preference is stored on the device. Use clear labels, visible category text, accessible touch targets, and a text explanation alongside the live map.
