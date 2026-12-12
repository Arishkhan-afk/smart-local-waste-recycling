package in.smartwasterecycling.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.graphics.Color;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Insets;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.location.Criteria;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.location.Geocoder;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.os.Handler;
import android.os.Looper;
import android.text.Editable;
import android.text.InputFilter;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowInsets;
import android.view.inputmethod.EditorInfo;
import android.webkit.WebResourceError;
import android.webkit.WebResourceRequest;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.HorizontalScrollView;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import android.util.Base64;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.label.ImageLabel;
import com.google.mlkit.vision.label.ImageLabeler;
import com.google.mlkit.vision.label.ImageLabeling;
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions;

public class MainActivity extends Activity {
    private static final int GREEN = Color.rgb(27, 67, 50);
    private static final int GREEN_LIGHT = Color.rgb(232, 241, 233);
    private static final int BG = Color.rgb(245, 246, 242);
    private static final int INK = Color.rgb(24, 34, 28);
    private static final int MUTED = Color.rgb(103, 115, 106);
    private static final int LINE = Color.rgb(225, 230, 223);
    private static final int REQUEST_LOCATION = 4102;
    private static final int REQUEST_NOTIFICATIONS = 4103;
    private static final int REQUEST_STARTUP_LOCATION = 4104;
    private static final int REQUEST_PHOTO = 4105;
    private static final int REQUEST_REPORT_LOCATION = 4106;
    private static final int SEARCH_RADIUS_METRES = 5000;

    private final String[] tabs = {"Overview", "Lookup", "Schedule", "Drop-offs", "Reports"};
    private final String[] categories = {"All", "Wet", "Dry", "Hazardous", "E-waste", "Confusing", "Special", "Reject"};
    private final List<Item> items = new ArrayList<>();
    private final ExecutorService network = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final ArrayDeque<LinearLayout> cardStack = new ArrayDeque<>();

    private LinearLayout root;
    private LinearLayout body;
    private LinearLayout mapSlot;
    private LinearLayout pointsList;
    private TextView locationStatusView;
    private Button areaButton;
    private WebView mapWebView;
    private String active = "Overview";
    private String selectedWard = "Ward 14 - Talwandi";
    private String category = "All";
    private String searchText = "";
    private String locationStatus = "Your location is used only for this search.";
    private SharedPreferences prefs;
    private LocationManager locationManager;
    private double userLatitude = Double.NaN;
    private double userLongitude = Double.NaN;
    private String selectedLocationName = "";
    private int locationRequestToken = 0;
    private boolean mapReady = false;
    private boolean suppressSearchCallback = false;
    private List<DropPoint> nearbyPoints = new ArrayList<>();
    private Bitmap selectedWastePhoto;
    private Bitmap reportPhoto;
    private ImageView reportPhotoPreview;
    private TextView photoResultView;
    private String reportPhotoBase64 = "";
    private String reportCoordinates = "";
    private boolean photoForReport = false;
    private int reportPhotoRequestCode = 0;

    @Override
    public void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(Color.WHITE);
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR | View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        prefs = getSharedPreferences("smart_local_waste", MODE_PRIVATE);
        if (prefs.getBoolean("map_location_selected", false)) {
            userLatitude = Double.longBitsToDouble(prefs.getLong("map_lat", Double.doubleToLongBits(Double.NaN)));
            userLongitude = Double.longBitsToDouble(prefs.getLong("map_lon", Double.doubleToLongBits(Double.NaN)));
            selectedLocationName = prefs.getString("map_area", "");
        }
        locationManager = (LocationManager) getSystemService(LOCATION_SERVICE);
        seedItems();
        show("Overview");
        mainHandler.post(() -> {
            if (hasLocationPermission()) {
                findCurrentLocation();
                return;
            }
            if (prefs.getBoolean("startup_location_prompted", false)) return;
            prefs.edit().putBoolean("startup_location_prompted", true).apply();
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_STARTUP_LOCATION);
        });
    }

    @Override
    protected void onDestroy() {
        disposeMapWebView();
        network.shutdownNow();
        super.onDestroy();
    }

    private void seedItems() {
        items.clear();
        try (InputStream in = getAssets().open("items.json"); BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder json = new StringBuilder(); String line;
            while ((line = reader.readLine()) != null) json.append(line);
            JSONArray rows = new JSONArray(json.toString());
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                items.add(new Item(row.optString("name"), row.optString("category"), row.optString("destination"), row.optString("instruction"), row.optString("tip")));
            }
            return;
        } catch (Exception ignored) { }
        items.add(new Item("Fruit and vegetable scraps", "Wet", "Green bin", "Put loose food scraps in the wet-waste container.", "Avoid mixing plastic wrappers."));
        items.add(new Item("Tea leaves and coffee grounds", "Wet", "Green bin", "Drain excess liquid before disposal.", "Remove staples where possible."));
        items.add(new Item("Greasy pizza box", "Confusing", "Split if possible", "Recycle clean, dry cardboard; put greasy sections with wet waste where accepted.", "Local rules differ. Ask your municipality if unsure."));
        items.add(new Item("Clean cardboard box", "Dry", "Blue/dry bin", "Flatten and keep it dry.", "Remove tape and food residue."));
        items.add(new Item("Newspaper", "Dry", "Blue/dry bin", "Bundle clean, dry paper.", "Keep away from wet waste."));
        items.add(new Item("Glass bottle", "Dry", "Blue/dry bin", "Rinse and place in the designated container.", "Follow local safety rules for broken glass."));
        items.add(new Item("PET water bottle", "Dry", "Blue/dry bin", "Empty, rinse and flatten if accepted locally.", "Keep the cap separate if required."));
        items.add(new Item("Multilayer snack packet", "Confusing", "Check local collection", "Most curbside programs do not accept multilayer packets.", "Use a verified take-back point if available."));
        items.add(new Item("AA battery", "Hazardous", "Special collection", "Tape terminals and take to a battery collection point.", "Do not put loose batteries in household bins."));
        items.add(new Item("Broken CFL bulb", "Hazardous", "Special collection", "Avoid breaking it; use an authorised collection point.", "If broken, ventilate and follow local guidance."));
        items.add(new Item("Mobile phone", "E-waste", "E-waste point", "Use an authorised e-waste collection or take-back service.", "Remove personal data before handover."));
        items.add(new Item("Used cooking oil", "Special", "Check local collection", "Store cooled oil in a sealed container and use local collection.", "Do not pour oil down the drain."));
        items.add(new Item("Medicine blister pack", "Confusing", "Check local collection", "Ask a pharmacy or local authority about collection.", "Do not flush medicines."));
        items.add(new Item("Cotton cloth", "Special", "Reuse / textile collection", "Reuse, donate, or find a textile collection point.", "Check local acceptance rules."));
        items.add(new Item("Disposable diaper", "Reject", "Wrapped residual waste", "Wrap and dispose according to local rules.", "Not recyclable in standard household collection."));
        items.add(new Item("Aluminium can", "Dry", "Blue/dry bin", "Empty and rinse before collection.", "Keep it separate from food waste."));
    }

    private void show(String tab) {
        active = tab;
        cardStack.clear();
        disposeMapWebView();
        mapSlot = null;
        pointsList = null;
        locationStatusView = null;
        areaButton = null;
        photoResultView = null;
        reportPhotoPreview = null;

        root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(Color.WHITE);
        if (Build.VERSION.SDK_INT >= 35) {
            root.setOnApplyWindowInsetsListener((view, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsets.Type.systemBars());
                view.setPadding(0, systemBars.top, 0, systemBars.bottom);
                return insets;
            });
        }

        LinearLayout top = new LinearLayout(this);
        top.setGravity(Gravity.CENTER_VERTICAL);
        top.setPadding(dp(16), dp(10), dp(12), dp(10));
        top.setBackgroundColor(Color.WHITE);
        LinearLayout titleBox = new LinearLayout(this);
        titleBox.setOrientation(LinearLayout.VERTICAL);
        TextView title = text("Smart Local Waste & Recycling", 17, INK, true);
        title.setMaxLines(2);
        titleBox.addView(title, match());
        titleBox.addView(text("LOCAL GUIDE  |  SAMPLE DATA", 10, MUTED, true), match());
        top.addView(titleBox, new LinearLayout.LayoutParams(0, -2, 1));

        areaButton = button(areaLabel(), false);
        areaButton.setTextSize(10);
        areaButton.setSingleLine(true);
        areaButton.setEllipsize(TextUtils.TruncateAt.END);
        areaButton.setMaxWidth(dp(142));
        areaButton.setContentDescription("Current area: " + areaLabel() + ". Tap to choose an example ward.");
        top.addView(areaButton);
        areaButton.setOnClickListener(v -> chooseWard());
        root.addView(top);

        ScrollView scroller = new ScrollView(this);
        scroller.setFillViewport(true);
        scroller.setBackgroundColor(BG);
        body = new LinearLayout(this);
        body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(14), dp(14), dp(14), dp(14));
        scroller.addView(body, new ScrollView.LayoutParams(-1, -2));
        root.addView(scroller, new LinearLayout.LayoutParams(-1, 0, 1));

        LinearLayout nav = new LinearLayout(this);
        nav.setBackgroundColor(Color.WHITE);
        nav.setPadding(dp(3), dp(4), dp(3), dp(4));
        for (String t : tabs) {
            Button b = button(t, t.equals(active));
            b.setTextSize(10);
            b.setMinHeight(dp(48));
            b.setPadding(dp(2), dp(5), dp(2), dp(5));
            b.setContentDescription(t + (t.equals(active) ? ", selected" : ""));
            nav.addView(b, new LinearLayout.LayoutParams(0, -2, 1));
            b.setOnClickListener(v -> show(t));
        }
        root.addView(nav);
        setContentView(root);

        switch (tab) {
            case "Overview": home(); break;
            case "Lookup": lookup(); break;
            case "Schedule": schedule(); break;
            case "Drop-offs": dropoffs(); break;
            case "Reports": reports(); break;
            default: home();
        }
    }

    private void disposeMapWebView() {
        mapReady = false;
        if (mapWebView == null) return;
        WebView oldMap = mapWebView;
        mapWebView = null;
        oldMap.stopLoading();
        oldMap.setWebViewClient(new WebViewClient());
        if (oldMap.getParent() instanceof ViewGroup) ((ViewGroup) oldMap.getParent()).removeView(oldMap);
        oldMap.destroy();
    }

    private String areaLabel() {
        if (!selectedLocationName.isEmpty()) return "Area: " + selectedLocationName;
        if (!Double.isNaN(userLatitude)) return String.format(Locale.getDefault(), "Area: %.3f, %.3f", userLatitude, userLongitude);
        String label = selectedWard.replace("Ward 14 - ", "").replace("Ward 12 - ", "");
        return "Area: " + label;
    }

    private void home() {
        card();
        ImageView hero = image(R.drawable.recycling_hero, "Illustration of sorted household recycling");
        add(hero, new LinearLayout.LayoutParams(-1, dp(122)));
        space(8);
        add(text("A clearer way to sort waste.", 23, INK, true));
        TextView intro = text("Look up everyday items, collection days and nearby recycling options.", 14, MUTED, false);
        intro.setMaxLines(3);
        add(intro);
        space(12);
        Button search = button("Search waste items", true);
        add(search, match());
        search.setOnClickListener(v -> show("Lookup"));
        endCard();

        card();
        heading("Next collection (sample timetable)");
        add(text(selectedWard, 13, MUTED, false));
        add(text(selectedWard.contains("Ward 12") ? "Dry collection  |  8:00 - 10:00 AM" : "Wet and dry  |  7:30 - 9:00 AM", 17, GREEN, true));
        space(4);
        CheckBox reminder = new CheckBox(this);
        reminder.setText("Remind me before the next sample collection");
        reminder.setTextSize(12);
        reminder.setMinHeight(dp(48));
        reminder.setTextColor(INK);
        reminder.setChecked(prefs.getBoolean("reminder", false));
        reminder.setOnCheckedChangeListener((b, checked) -> {
            if (checked) enableReminder(); else disableReminder();
        });
        add(reminder);
        add(text("This uses the example collection time. Local pickup schedules have not been verified.", 11, MUTED, false));
        endCard();

        card();
        heading("Quick guide");
        add(text("Tap an item to see simple disposal tips.", 12, MUTED, false));
        space(8);
        LinearLayout grid = new LinearLayout(this);
        grid.setOrientation(LinearLayout.VERTICAL);
        for (int i = 0; i < items.size(); i += 2) {
            LinearLayout row = new LinearLayout(this);
            Item first = items.get(i);
            Button a = tile(first);
            LinearLayout.LayoutParams aParams = new LinearLayout.LayoutParams(0, -2, 1);
            aParams.setMargins(0, dp(3), dp(4), dp(3));
            row.addView(a, aParams);
            if (i + 1 < items.size()) {
                Button b = tile(items.get(i + 1));
                LinearLayout.LayoutParams bParams = new LinearLayout.LayoutParams(0, -2, 1);
                bParams.setMargins(dp(4), dp(3), 0, dp(3));
                row.addView(b, bParams);
            }
            grid.addView(row, match());
        }
        add(grid);
        endCard();

        card();
        heading("Before you set anything out");
        notice("Ward names, collection times and disposal tips on this screen are examples. Check your local council's latest instructions.");
        endCard();
    }

    private Button tile(Item item) {
        Button b = button(item.name + "\n" + item.category, false);
        b.setTextSize(12);
        b.setGravity(Gravity.START | Gravity.CENTER_VERTICAL);
        b.setMinHeight(dp(68));
        b.setCompoundDrawablePadding(dp(8));
        b.setCompoundDrawablesRelativeWithIntrinsicBounds(getDrawable(categoryIcon(item.category)), null, null, null);
        b.setContentDescription(item.name + ", " + item.category + ". Open disposal tips.");
        b.setOnClickListener(v -> {
            searchText = item.name;
            category = "All";
            show("Lookup");
        });
        return b;
    }

    private void lookup() {
        card();
        heading("Waste item lookup");
        add(text("Search the starter guide. Local collection rules can vary.", 12, MUTED, false));
        space(8);
        EditText field = input("Try battery, cardboard or pizza box");
        field.setText(searchText);
        add(field, match());
        field.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (!suppressSearchCallback) {
                    searchText = s.toString();
                    renderResults();
                }
            }
            @Override public void afterTextChanged(Editable e) {}
        });
        field.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                ((android.view.inputmethod.InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                        .hideSoftInputFromWindow(field.getWindowToken(), 0);
                return true;
            }
            return false;
        });

        HorizontalScrollView filters = new HorizontalScrollView(this);
        filters.setHorizontalScrollBarEnabled(false);
        LinearLayout filterRow = new LinearLayout(this);
        for (String c : categories) {
            Button b = button(c, c.equals(category));
            b.setTextSize(11);
            b.setMinHeight(dp(42));
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
            p.setMargins(0, dp(5), dp(6), dp(5));
            filterRow.addView(b, p);
            b.setOnClickListener(v -> {
                category = c;
                show("Lookup");
            });
        }
        filters.addView(filterRow);
        add(filters, match());
        space(4);
        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        results.setTag("results");
        add(results, match());
        renderResults();
        endCard();

        card();
        heading("Identify an item from a photo");
        add(text("Choose a photo or take one. Image labeling runs on this phone; results are suggestions, so check the item and local rules.", 12, MUTED, false));
        Button photo = button("Choose photo or open camera", true);
        add(photo, match());
        photo.setOnClickListener(v -> choosePhoto(false));
        ImageView preview = new ImageView(this);
        preview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        preview.setContentDescription("Selected waste item photo");
        if (selectedWastePhoto != null) {
            preview.setImageBitmap(selectedWastePhoto);
            LinearLayout.LayoutParams p = match(); p.height = dp(180); p.topMargin = dp(8); add(preview, p);
        }
        photoResultView = text("Image results will appear here.", 13, GREEN, false);
        photoResultView.setPadding(0, dp(8), 0, 0);
        add(photoResultView);
        endCard();
    }

    private void renderResults() {
        if (body == null) return;
        View found = body.findViewWithTag("results");
        if (!(found instanceof LinearLayout)) return;
        LinearLayout list = (LinearLayout) found;
        list.removeAllViews();
        int count = 0;
        for (Item item : items) {
            if (!category.equals("All") && !item.category.equalsIgnoreCase(category)) continue;
            String query = searchText.trim().toLowerCase(Locale.ROOT);
            if (!query.isEmpty()
                    && !item.name.toLowerCase(Locale.ROOT).contains(query)
                    && !item.instruction.toLowerCase(Locale.ROOT).contains(query)) continue;
            cardInto(list);
            LinearLayout row = new LinearLayout(this);
            row.setGravity(Gravity.CENTER_VERTICAL);
            ImageView icon = image(categoryIcon(item.category), item.category + " waste");
            row.addView(icon, new LinearLayout.LayoutParams(dp(46), dp(46)));
            LinearLayout details = new LinearLayout(this);
            details.setOrientation(LinearLayout.VERTICAL);
            TextView title = text(item.name, 15, GREEN, true);
            title.setMaxLines(3);
            details.addView(title, match());
            details.addView(text(item.category + "  |  " + item.destination, 12, INK, true), match());
            LinearLayout.LayoutParams detailParams = new LinearLayout.LayoutParams(0, -2, 1);
            detailParams.leftMargin = dp(10);
            row.addView(details, detailParams);
            add(row);
            space(6);
            add(text(item.instruction, 13, MUTED, false));
            add(text("Tip: " + item.tip, 12, MUTED, false));
            endCardInto(list);
            count++;
        }
        if (count == 0) {
            TextView empty = text("No matching items. Try a shorter search or a different category.", 13, MUTED, false);
            empty.setPadding(dp(4), dp(12), dp(4), dp(12));
            list.addView(empty, match());
        }
    }

    private void choosePhoto(boolean forReport) {
        photoForReport = forReport;
        new android.app.AlertDialog.Builder(this).setTitle(forReport ? "Add a report photo" : "Choose an item photo")
                .setItems(new String[]{"Take a photo", "Choose from photos"}, (dialog, which) -> {
                    try {
                        Intent intent;
                        if (which == 0) intent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
                        else { intent = new Intent(Intent.ACTION_GET_CONTENT); intent.setType("image/*"); }
                        reportPhotoRequestCode = which;
                        startActivityForResult(intent, REQUEST_PHOTO);
                    } catch (Exception e) { toast("No camera or photo picker is available."); }
                }).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_PHOTO || resultCode != RESULT_OK || data == null) return;
        try {
            Bitmap bitmap;
            if (reportPhotoRequestCode == 0) {
                Object captured = data.getExtras() == null ? null : data.getExtras().get("data");
                if (!(captured instanceof Bitmap)) { toast("Camera did not return a photo. Try choosing one from Photos."); return; }
                bitmap = (Bitmap) captured;
            } else {
                Uri uri = data.getData();
                if (uri == null) return;
                try (InputStream in = getContentResolver().openInputStream(uri)) { bitmap = BitmapFactory.decodeStream(in); }
            }
            if (bitmap == null) { toast("Could not open that photo."); return; }
            Bitmap scaled = resizeBitmap(bitmap, 1280);
            if (photoForReport) {
                reportPhoto = scaled;
                reportPhotoBase64 = encodePhoto(scaled);
                if (reportPhotoPreview != null) reportPhotoPreview.setImageBitmap(scaled);
            } else {
                selectedWastePhoto = scaled;
                show("Lookup");
                classifyPhoto(scaled);
            }
        } catch (Exception e) { toast("Could not load that photo."); }
    }

    private Bitmap resizeBitmap(Bitmap source, int maxSide) {
        int width = source.getWidth(), height = source.getHeight();
        float scale = Math.min(1f, (float) maxSide / Math.max(width, height));
        if (scale >= 1f) return source;
        return Bitmap.createScaledBitmap(source, Math.max(1, (int)(width * scale)), Math.max(1, (int)(height * scale)), true);
    }

    private String encodePhoto(Bitmap bitmap) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        int quality = 78;
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
        while (out.size() > 240 * 1024 && quality > 40) {
            out.reset(); quality -= 8; bitmap.compress(Bitmap.CompressFormat.JPEG, quality, out);
        }
        return Base64.encodeToString(out.toByteArray(), Base64.NO_WRAP);
    }

    private void classifyPhoto(Bitmap bitmap) {
        if (photoResultView != null) photoResultView.setText("Looking at the photo on this device…");
        ImageLabeler labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS);
        labeler.process(InputImage.fromBitmap(bitmap, 0)).addOnSuccessListener(labels -> {
            StringBuilder summary = new StringBuilder("Image labels (on-device):\n");
            String top = ""; float confidence = 0f; int shown = 0;
            for (ImageLabel label : labels) {
                if (shown++ >= 3) break;
                summary.append("• ").append(label.getText()).append(" · ").append(Math.round(label.getConfidence() * 100)).append("%\n");
                if (top.isEmpty()) { top = label.getText(); confidence = label.getConfidence(); }
            }
            String category = categoryForLabel(top);
            if (confidence < 0.35f || category == null) summary.append("Could not confidently choose a waste category. Search the item or select a category yourself.");
            else {
                summary.append("Suggested guide category: ").append(category).append(". Confirm the material before disposal.");
                final String suggested = category;
                searchText = top;
                this.category = suggested;
            }
            if (photoResultView != null) photoResultView.setText(summary.toString());
            if (confidence >= 0.35f && category != null) renderResults();
        }).addOnFailureListener(error -> { if (photoResultView != null) photoResultView.setText("Could not label this photo. Try a brighter close-up, or search by name."); });
    }

    private String categoryForLabel(String label) {
        String s = label == null ? "" : label.toLowerCase(Locale.ROOT);
        if (s.contains("battery") || s.contains("chemical") || s.contains("medicine") || s.contains("syringe") || s.contains("bulb")) return "Hazardous";
        if (s.contains("phone") || s.contains("computer") || s.contains("electronic") || s.contains("laptop") || s.contains("charger")) return "E-waste";
        if (s.contains("bottle") || s.contains("plastic") || s.contains("can") || s.contains("metal") || s.contains("glass") || s.contains("paper") || s.contains("cardboard")) return "Dry";
        if (s.contains("food") || s.contains("vegetable") || s.contains("fruit") || s.contains("plant")) return "Wet";
        return null;
    }

    private void savePickupRequest(String type, String note) {
        if (note.isEmpty()) { toast("Add a nearby landmark so the pickup request has a location."); return; }
        try {
            JSONArray rows = new JSONArray(prefs.getString("pickup_requests", "[]"));
            String localKey = UUID.randomUUID().toString();
            String ward = selectedWard;
            JSONObject row = new JSONObject(); row.put("type", type); row.put("note", note); row.put("ward", ward); row.put("status", "Pending"); row.put("created", System.currentTimeMillis()); row.put("localKey", localKey); row.put("serverId", JSONObject.NULL); rows.put(0, row);
            prefs.edit().putString("pickup_requests", rows.toString()).apply();
            toast("Pickup request saved on this phone."); show("Schedule");
            network.execute(() -> postPickup(localKey, type, note, ward));
        } catch (Exception e) { toast("Could not save the request."); }
    }

    private void renderPickupRequests() {
        if (body == null) return;
        View target = body.findViewWithTag("pickupRequests"); if (!(target instanceof LinearLayout)) return;
        LinearLayout list = (LinearLayout) target; list.removeAllViews();
        try {
            JSONArray rows = new JSONArray(prefs.getString("pickup_requests", "[]"));
            if (rows.length() == 0) { list.addView(text("No pickup requests yet.", 12, MUTED, false), match()); return; }
            for (int i = 0; i < rows.length(); i++) {
                JSONObject row = rows.getJSONObject(i);
                cardInto(list);
                add(text(row.optString("type") + " · " + row.optString("status", "Pending"), 13, GREEN, true));
                add(text(row.optString("note") + "\n" + (row.isNull("serverId") ? "Saved on this phone · awaiting server" : "Request " + row.optLong("serverId") + " · status sync available"), 12, MUTED, false));
                if (!row.isNull("serverId")) {
                    long id = row.optLong("serverId"); Button refresh = button("Refresh request status", false); add(refresh, match());
                    refresh.setOnClickListener(v -> refreshPickupStatus(id));
                }
                endCardInto(list);
            }
        } catch (Exception ignored) { }
    }

    private void postPickup(String localKey, String type, String note, String ward) {
        HttpURLConnection connection = null;
        try {
            JSONObject body = new JSONObject(); body.put("type", type); body.put("location", note); body.put("ward", ward);
            connection = (HttpURLConnection) new URL(BuildConfig.BACKEND_BASE_URL + "/api/pickups").openConnection();
            connection.setRequestMethod("POST"); connection.setConnectTimeout(1800); connection.setReadTimeout(2500); connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (OutputStream out = connection.getOutputStream()) { out.write(body.toString().getBytes(StandardCharsets.UTF_8)); }
            if (connection.getResponseCode() < 200 || connection.getResponseCode() >= 300) return;
            StringBuilder result = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) { String line; while ((line=reader.readLine())!=null) result.append(line); }
            long id = new JSONObject(result.toString()).optLong("id", -1);
            if (id > 0) {
                JSONArray rows = new JSONArray(prefs.getString("pickup_requests", "[]"));
                for (int i=0;i<rows.length();i++) { JSONObject row=rows.getJSONObject(i); if (localKey.equals(row.optString("localKey"))) { row.put("serverId", id); break; } }
                prefs.edit().putString("pickup_requests", rows.toString()).apply();
                mainHandler.post(() -> { if ("Schedule".equals(active)) show("Schedule"); });
            }
        } catch (Exception ignored) { }
        finally { if (connection != null) connection.disconnect(); }
    }

    private void refreshPickupStatus(long id) {
        network.execute(() -> {
            HttpURLConnection connection = null;
            try {
                connection=(HttpURLConnection)new URL(BuildConfig.BACKEND_BASE_URL+"/api/pickups/"+id).openConnection();
                connection.setConnectTimeout(1800); connection.setReadTimeout(2500);
                if (connection.getResponseCode()<200 || connection.getResponseCode()>=300) throw new IllegalStateException();
                StringBuilder result=new StringBuilder();
                try (BufferedReader reader=new BufferedReader(new InputStreamReader(connection.getInputStream(),StandardCharsets.UTF_8))) { String line; while((line=reader.readLine())!=null) result.append(line); }
                String status=new JSONObject(result.toString()).optString("status","Pending");
                JSONArray rows=new JSONArray(prefs.getString("pickup_requests","[]"));
                for(int i=0;i<rows.length();i++){JSONObject row=rows.getJSONObject(i);if(row.optLong("serverId")==id){row.put("status",status);break;}}
                prefs.edit().putString("pickup_requests",rows.toString()).apply();
                mainHandler.post(()->{toast("Pickup status: "+status);if("Schedule".equals(active))show("Schedule");});
            } catch(Exception e){mainHandler.post(()->toast("Could not refresh. Check the project server connection."));}
            finally{if(connection!=null)connection.disconnect();}
        });
    }

    private void renderStakeholderDropoffs() {
        try (InputStream in = getAssets().open("stakeholder_dropoffs.json"); BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder json = new StringBuilder(); String line; while ((line = reader.readLine()) != null) json.append(line);
            JSONArray rows = new JSONArray(json.toString());
            for (int i = 0; i < rows.length(); i++) {
                JSONObject p = rows.getJSONObject(i); cardInto(body);
                add(text(p.optString("name") + " · UNVERIFIED", 14, GREEN, true));
                add(text(p.optString("address") + "\nAccepts: " + p.optString("accepts") + "\nHours: " + p.optString("hours"), 12, MUTED, false));
                Button directions = button("Navigate", false); add(directions, match());
                double lat=p.optDouble("lat"), lon=p.optDouble("lon"); String name=p.optString("name");
                directions.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("geo:"+lat+","+lon+"?q="+lat+","+lon+"("+Uri.encode(name)+")"))); } catch (Exception e) { toast("No maps app is available."); } });
                String phone=p.optString("phone"); if (!phone.isEmpty()) { Button call=button("Call to verify: "+phone,false); add(call,match()); call.setOnClickListener(v -> { try { startActivity(new Intent(Intent.ACTION_DIAL,Uri.fromParts("tel",phone,null))); } catch (Exception ignored) {} }); }
                endCardInto(body);
            }
        } catch (Exception e) { add(text("Could not load the stakeholder centre list.",12,MUTED,false)); }
    }

    private void schedule() {
        card();
        ImageView scheduleArt = image(R.drawable.recycling_hero, "Illustration of waste sorting bins");
        add(scheduleArt, new LinearLayout.LayoutParams(-1, dp(102)));
        heading("Weekly collection plan (sample)");
        add(text(selectedWard, 13, MUTED, false));
        space(8);
        String[][] rows = selectedWard.contains("Ward 12")
                ? new String[][]{{"Monday", "Dry", "8:00 - 10:00 AM"}, {"Wednesday", "Wet", "8:00 - 10:00 AM"}, {"Friday", "Dry", "8:00 - 10:00 AM"}, {"Sunday", "Wet", "8:00 - 10:00 AM"}}
                : new String[][]{{"Monday", "Wet and dry", "7:30 - 9:00 AM"}, {"Tuesday", "No regular pickup", "-"}, {"Wednesday", "Wet and dry", "7:30 - 9:00 AM"}, {"Thursday", "No regular pickup", "-"}, {"Friday", "Wet and dry", "7:30 - 9:00 AM"}, {"Saturday", "No regular pickup", "-"}, {"Sunday", "No regular pickup", "-"}};
        for (String[] row : rows) {
            cardInto(body);
            add(text(row[0], 14, INK, true));
            add(text(row[1] + "  |  " + row[2], 13, GREEN, true));
            endCardInto(body);
        }
        notice("Sample timetable only. Check the current schedule from your local authority.");
        endCard();

        card();
        heading("Request a pickup");
        add(text("Create a local demo request and follow its status here. A municipal service connection is not configured yet.", 12, MUTED, false));
        Spinner pickupType = new Spinner(this);
        pickupType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, new String[]{"Household dry recyclables", "E-waste", "Bulky item", "Overflowing bin", "Other"}));
        add(pickupType, match());
        EditText pickupNote = input("Nearby landmark or pickup note");
        add(pickupNote, match());
        Button pickup = button("Submit pickup request", true); add(pickup, match());
        pickup.setOnClickListener(v -> savePickupRequest(pickupType.getSelectedItem().toString(), pickupNote.getText().toString().trim()));
        LinearLayout requests = new LinearLayout(this); requests.setOrientation(LinearLayout.VERTICAL); requests.setTag("pickupRequests"); add(requests, match()); renderPickupRequests();
        endCard();
    }

    private void dropoffs() {
        card();
        heading("Recycling points near you");
        add(text("Find public recycling locations listed on OpenStreetMap.", 13, MUTED, false));
        space(8);

        mapSlot = new LinearLayout(this);
        mapSlot.setOrientation(LinearLayout.VERTICAL);
        mapSlot.setGravity(Gravity.CENTER);
        mapSlot.setBackground(background(GREEN_LIGHT, 12));
        LinearLayout.LayoutParams mapSlotParams = match();
        mapSlotParams.height = dp(176);
        add(mapSlot, mapSlotParams);
        if (Double.isNaN(userLatitude)) {
            ImageView mapArt = image(R.drawable.location_illustration, "Map pin illustration");
            mapSlot.addView(mapArt, new LinearLayout.LayoutParams(-1, dp(126)));
            TextView mapHint = text("Your map appears here after you choose to share your location.", 12, GREEN, true);
            mapHint.setGravity(Gravity.CENTER);
            mapHint.setPadding(dp(12), dp(2), dp(12), dp(10));
            mapSlot.addView(mapHint, match());
        } else {
            createMap(userLatitude, userLongitude);
        }
        add(text("Map tiles: OpenStreetMap contributors", 10, MUTED, false));
        space(8);

        locationStatusView = text(locationStatus, 12, MUTED, false);
        add(locationStatusView);
        space(6);
        Button locate = button(Double.isNaN(userLatitude) ? "Use my location" : "Refresh nearby places", true);
        add(locate, match());
        locate.setOnClickListener(v -> requestLocationForNearbyPlaces());
        space(6);
        TextView privacy = text("Location permission is requested on first launch or when you tap this button. Android's geocoder uses your coordinates for the area name; OpenStreetMap receives them for nearby searches. A map point you choose is saved on this phone for the header.", 11, MUTED, false);
        add(privacy);

        pointsList = new LinearLayout(this);
        pointsList.setOrientation(LinearLayout.VERTICAL);
        add(pointsList, match());
        if (!Double.isNaN(userLatitude)) {
            if (nearbyPoints.isEmpty() && locationStatus.startsWith("Searching")) {
                showNoPointsYet("Searching OpenStreetMap for nearby recycling locations...");
            } else if (!nearbyPoints.isEmpty()) {
                renderNearbyPoints(nearbyPoints);
            } else if (locationStatus.startsWith("No recycling") || locationStatus.startsWith("Could not")) {
                showNoPointsYet(locationStatus);
            }
        }
        endCard();

        card();
        heading("About these locations");
        notice("OpenStreetMap entries may be incomplete or out of date. Check the location and accepted materials before travelling. Map data: OpenStreetMap contributors.");
        endCard();

        card();
        heading("Stakeholder suggested centres");
        add(text("These workbook entries are unverified. Call first to confirm the address, hours, accepted materials and drop-off access.", 12, MUTED, false));
        renderStakeholderDropoffs();
        endCard();
    }

    private void requestLocationForNearbyPlaces() {
        if (!hasLocationPermission()) {
            locationStatus = "Choose Allow while using the app to find nearby places.";
            show("Drop-offs");
            requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_LOCATION);
            return;
        }
        findCurrentLocation();
    }

    private boolean hasLocationPermission() {
        return checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                || checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, String[] permissions, int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_STARTUP_LOCATION) {
            if (hasLocationPermission()) findCurrentLocation();
            else toast("Location is off. You can still use the guide and allow it later from Drop-offs.");
            return;
        }
        if (requestCode == REQUEST_NOTIFICATIONS) {
            boolean granted = Build.VERSION.SDK_INT < 33 || checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED;
            if (granted) {
                prefs.edit().putBoolean("reminder", true).apply();
                scheduleSampleReminder();
                toast("Sample collection reminder enabled.");
            } else {
                prefs.edit().putBoolean("reminder", false).apply();
                toast("Notifications are off. Allow them in Settings to enable reminders.");
            }
            show("Overview");
            return;
        }
        if (requestCode == REQUEST_REPORT_LOCATION) {
            if (hasLocationPermission()) {
                findCurrentLocation();
                toast("Location is ready. Tap Attach current location again to add it to this report.");
            } else toast("Location was not attached. You can still submit a report without it.");
            return;
        }
        if (requestCode != REQUEST_LOCATION) return;
        if (hasLocationPermission()) {
            findCurrentLocation();
        } else {
            locationStatus = "Location permission was not allowed. You can still browse other sections.";
            show("Drop-offs");
        }
    }

    private void enableReminder() {
        if (Build.VERSION.SDK_INT >= 33 && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, REQUEST_NOTIFICATIONS);
            return;
        }
        prefs.edit().putBoolean("reminder", true).apply();
        scheduleSampleReminder();
        toast("Sample collection reminder enabled.");
    }

    private void disableReminder() {
        prefs.edit().putBoolean("reminder", false).apply();
        AlarmManager alarms = (AlarmManager) getSystemService(ALARM_SERVICE);
        PendingIntent pending = reminderPendingIntent(PendingIntent.FLAG_NO_CREATE);
        if (alarms != null && pending != null) alarms.cancel(pending);
        toast("Reminder turned off.");
    }

    private PendingIntent reminderPendingIntent(int extraFlags) {
        Intent intent = new Intent(this, CollectionReminderReceiver.class);
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | extraFlags;
        if (Build.VERSION.SDK_INT >= 23) flags |= PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(this, 74, intent, flags);
    }

    private void scheduleSampleReminder() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null && Build.VERSION.SDK_INT >= 26) {
            manager.createNotificationChannel(new NotificationChannel("collection_reminders", "Collection reminders", NotificationManager.IMPORTANCE_DEFAULT));
        }
        Calendar next = Calendar.getInstance();
        next.set(Calendar.SECOND, 0);
        next.set(Calendar.MILLISECOND, 0);
        next.set(Calendar.MINUTE, 0);
        next.set(Calendar.HOUR_OF_DAY, selectedWard.contains("Ward 12") ? 7 : 6); // thirty minutes before the sample pickup window
        for (int i = 0; i < 8; i++) {
            int day = next.get(Calendar.DAY_OF_WEEK);
            boolean pickupDay = selectedWard.contains("Ward 12")
                    ? day == Calendar.MONDAY || day == Calendar.WEDNESDAY || day == Calendar.FRIDAY || day == Calendar.SUNDAY
                    : day == Calendar.MONDAY || day == Calendar.WEDNESDAY || day == Calendar.FRIDAY;
            if (pickupDay && next.getTimeInMillis() > System.currentTimeMillis()) break;
            next.add(Calendar.DAY_OF_YEAR, 1);
        }
        AlarmManager alarms = (AlarmManager) getSystemService(ALARM_SERVICE);
        PendingIntent pending = reminderPendingIntent(0);
        if (alarms != null) alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next.getTimeInMillis(), pending);
    }

    private void findCurrentLocation() {
        locationStatus = "Finding your position...";
        updateLocationStatus();
        final int token = ++locationRequestToken;
        // Android may already have a recent coarse or GPS fix. Use it immediately
        // so the map can open while the operating system refreshes the position.
        Location cachedLocation = lastKnownLocation();
        if (cachedLocation != null && System.currentTimeMillis() - cachedLocation.getTime() < 30 * 60 * 1000L) {
            onLocationResult(token, cachedLocation, "cached");
            return;
        }
        mainHandler.postDelayed(() -> {
            if (token == locationRequestToken && locationStatus.equals("Finding your position...")) {
                locationStatus = "Location is taking too long. Check that Location is turned on, then try again.";
                if (active.equals("Drop-offs")) show("Drop-offs");
            }
        }, 22000);

        String provider = bestProvider();
        if (provider == null) {
            locationStatus = "Turn on Location in Android settings, then try again.";
            if (active.equals("Drop-offs")) show("Drop-offs");
            return;
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            try {
                locationManager.getCurrentLocation(provider, new CancellationSignal(), getMainExecutor(),
                        location -> onLocationResult(token, location, provider));
                if (LocationManager.NETWORK_PROVIDER.equals(provider)) {
                    mainHandler.postDelayed(() -> {
                        if (token == locationRequestToken && Double.isNaN(userLatitude)) requestFallbackGps(token);
                    }, 4000);
                }
            } catch (SecurityException | IllegalArgumentException ex) {
                onLocationResult(token, null, provider);
            }
        } else {
            requestSingleLocation(provider, token);
        }
    }

    private Location lastKnownLocation() {
        if (locationManager == null || !hasLocationPermission()) return null;
        try {
            Location best = null;
            for (String provider : new String[]{LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER}) {
                Location candidate = locationManager.getLastKnownLocation(provider);
                if (candidate != null && (best == null || candidate.getTime() > best.getTime())) best = candidate;
            }
            return best;
        } catch (SecurityException | IllegalArgumentException ignored) {
            return null;
        }
    }

    private String bestProvider() {
        if (locationManager == null) return null;
        try {
            if (locationManager.isProviderEnabled(LocationManager.NETWORK_PROVIDER)) return LocationManager.NETWORK_PROVIDER;
            if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) return LocationManager.GPS_PROVIDER;
            Criteria criteria = new Criteria();
            criteria.setAccuracy(Criteria.ACCURACY_COARSE);
            return locationManager.getBestProvider(criteria, true);
        } catch (SecurityException ignored) {
            return null;
        }
    }

    private void requestSingleLocation(String provider, int token) {
        try {
            Location last = locationManager.getLastKnownLocation(provider);
            if (last != null && System.currentTimeMillis() - last.getTime() < 300000) {
                onLocationResult(token, last, provider);
                return;
            }
            locationManager.requestSingleUpdate(provider, new LocationListener() {
                @Override public void onLocationChanged(Location location) { onLocationResult(token, location, provider); }
                @Override public void onProviderDisabled(String p) { onLocationResult(token, null, provider); }
                @Override public void onProviderEnabled(String p) {}
                @Override public void onStatusChanged(String p, int status, Bundle extras) {}
            }, Looper.getMainLooper());
        } catch (SecurityException | IllegalArgumentException ex) {
            onLocationResult(token, null, provider);
        }
    }

    private void onLocationResult(int token, Location location, String provider) {
        if (token != locationRequestToken || isFinishing()) return;
        if (location == null && LocationManager.NETWORK_PROVIDER.equals(provider)
                && locationManager != null && hasLocationPermission()) {
            try {
                if (locationManager.isProviderEnabled(LocationManager.GPS_PROVIDER)) {
                    requestFallbackGps(token);
                    return;
                }
            } catch (SecurityException ignored) {}
        }
        if (location == null) {
            // Keep the screen on its waiting message; the other provider or timeout may still succeed.
            return;
        }
        locationRequestToken++;
        userLatitude = location.getLatitude();
        userLongitude = location.getLongitude();
        selectedLocationName = "";
        prefs.edit().putBoolean("map_location_selected", false).putString("map_area", "").apply();
        nearbyPoints.clear();
        locationStatus = "Searching within 5 km...";
        if (active.equals("Drop-offs")) {
            show("Drop-offs");
            fetchNearbyPoints(userLatitude, userLongitude);
        }
        reverseGeocode(userLatitude, userLongitude);
    }

    private void requestFallbackGps(int token) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                locationManager.getCurrentLocation(LocationManager.GPS_PROVIDER, new CancellationSignal(),
                        getMainExecutor(), location -> onLocationResult(token, location, LocationManager.GPS_PROVIDER));
            } else {
                requestSingleLocation(LocationManager.GPS_PROVIDER, token);
            }
        } catch (SecurityException | IllegalArgumentException ex) {
            // The regular timeout will show a retry message if neither provider returns a fix.
        }
    }

    private void createMap(double latitude, double longitude) {
        if (mapSlot == null) return;
        mapSlot.removeAllViews();
        mapWebView = new WebView(this);
        mapWebView.setBackgroundColor(GREEN_LIGHT);
        WebSettings settings = mapWebView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setCacheMode(WebSettings.LOAD_DEFAULT);
        settings.setAllowFileAccess(false);
        settings.setAllowContentAccess(false);
        settings.setUserAgentString("SmartLocalWasteRecycling/" + BuildConfig.VERSION_NAME + " (Android app)");
        mapWebView.setWebViewClient(new WebViewClient() {
            @Override
            public boolean shouldOverrideUrlLoading(WebView view, WebResourceRequest request) {
                Uri uri = request.getUrl();
                if ("slwr".equals(uri.getScheme()) && "select".equals(uri.getHost())) {
                    try {
                        selectMapLocation(Double.parseDouble(uri.getQueryParameter("lat")), Double.parseDouble(uri.getQueryParameter("lon")));
                    } catch (Exception ignored) { toast("Could not use that map point."); }
                    return true;
                }
                return false;
            }

            @Override
            public boolean shouldOverrideUrlLoading(WebView view, String url) {
                Uri uri = Uri.parse(url);
                if ("slwr".equals(uri.getScheme()) && "select".equals(uri.getHost())) {
                    try { selectMapLocation(Double.parseDouble(uri.getQueryParameter("lat")), Double.parseDouble(uri.getQueryParameter("lon"))); }
                    catch (Exception ignored) { toast("Could not use that map point."); }
                    return true;
                }
                return false;
            }

            @Override
            public void onPageFinished(WebView view, String url) {
                if (view != mapWebView) return;
                mapReady = true;
                if (!nearbyPoints.isEmpty()) sendPointsToMap(nearbyPoints);
            }

            @Override
            public void onReceivedError(WebView view, WebResourceRequest request, WebResourceError error) {
                super.onReceivedError(view, request, error);
                if (view == mapWebView && request.isForMainFrame()) {
                    locationStatus = "The map needs an internet connection. Your search location stays on this phone.";
                    updateLocationStatus();
                }
            }
        });
        mapSlot.addView(mapWebView, new LinearLayout.LayoutParams(-1, dp(240)));
        String html = mapHtml(latitude, longitude);
        mapWebView.loadDataWithBaseURL("https://appassets.androidplatform.net/", html, "text/html", "UTF-8", null);
    }

    private String mapHtml(double latitude, double longitude) {
        return "<!doctype html><html><head><meta name='viewport' content='width=device-width,initial-scale=1,maximum-scale=1,user-scalable=no'>"
                + "<link rel='stylesheet' href='https://unpkg.com/leaflet@1.9.4/dist/leaflet.css'>"
                + "<style>html,body,#map{height:100%;width:100%;margin:0;background:#e8f1e9} .leaflet-control-attribution{font-size:10px} .leaflet-popup-content{font:14px sans-serif}</style>"
                + "<script src='https://unpkg.com/leaflet@1.9.4/dist/leaflet.js'></script></head><body><div id='map'></div><script>"
                + "if(!window.L){document.getElementById('map').innerHTML='<div style=\"box-sizing:border-box;height:100%;padding:24px;display:flex;align-items:center;justify-content:center;text-align:center;color:#1b4332;font:16px sans-serif\">Map could not load. Check your internet connection and tap Use my location to retry.</div>';}else{"
                + "const map=L.map('map',{zoomControl:true,scrollWheelZoom:false}).setView([" + latitude + "," + longitude + "],14);"
                + "L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png',{maxZoom:19,attribution:'&copy; <a href=\"https://www.openstreetmap.org/copyright\">OpenStreetMap contributors</a>'}).addTo(map);"
                + "L.circleMarker([" + latitude + "," + longitude + "],{radius:9,color:'#fff',weight:3,fillColor:'#1676d2',fillOpacity:1}).addTo(map).bindPopup('Your approximate location');"
                + "map.on('click',function(e){window.location.href='slwr://select?lat='+e.latlng.lat+'&lon='+e.latlng.lng;});"
                + "window.addPoints=function(points){points.forEach(function(p){var box=document.createElement('div');var name=document.createElement('strong');name.textContent=p.name;var info=document.createElement('div');info.textContent=p.materials;box.appendChild(name);box.appendChild(info);L.circleMarker([p.lat,p.lon],{radius:8,color:'#fff',weight:2,fillColor:'#1b7a55',fillOpacity:1}).addTo(map).bindPopup(box);});};"
                + "setTimeout(function(){map.invalidateSize();},250);}</script></body></html>";
    }

    private void selectMapLocation(double latitude, double longitude) {
        userLatitude = latitude;
        userLongitude = longitude;
        selectedLocationName = "";
        prefs.edit().putBoolean("map_location_selected", true)
                .putLong("map_lat", Double.doubleToLongBits(latitude))
                .putLong("map_lon", Double.doubleToLongBits(longitude)).putString("map_area", "").apply();
        nearbyPoints.clear();
        locationStatus = "Map area selected. Looking for nearby recycling points...";
        show("Drop-offs");
        fetchNearbyPoints(latitude, longitude);
        reverseGeocode(latitude, longitude);
    }

    private void reverseGeocode(double latitude, double longitude) {
        if (!Geocoder.isPresent()) return;
        Geocoder geocoder = new Geocoder(this, Locale.getDefault());
        if (Build.VERSION.SDK_INT >= 33) {
            geocoder.getFromLocation(latitude, longitude, 1, addresses -> {
                String area = addresses.isEmpty() ? "" : addresses.get(0).getSubLocality();
                if (area == null || area.isEmpty()) area = addresses.isEmpty() ? "" : addresses.get(0).getLocality();
                applyAreaName(area);
            });
        } else {
            network.execute(() -> {
                try {
                    List<android.location.Address> addresses = geocoder.getFromLocation(latitude, longitude, 1);
                    String area = addresses == null || addresses.isEmpty() ? "" : addresses.get(0).getSubLocality();
                    if (area == null || area.isEmpty()) area = addresses == null || addresses.isEmpty() ? "" : addresses.get(0).getLocality();
                    final String result = area;
                    runOnUiThread(() -> applyAreaName(result));
                } catch (Exception ignored) {}
            });
        }
    }

    private void applyAreaName(String area) {
        if (area == null || area.trim().isEmpty()) return;
        selectedLocationName = area.trim();
        prefs.edit().putString("map_area", selectedLocationName).apply();
        if (areaButton != null) {
            areaButton.setText(areaLabel());
            areaButton.setContentDescription("Current area: " + areaLabel() + ". Tap to choose an example ward.");
        }
    }

    private void fetchNearbyPoints(double latitude, double longitude) {
        network.execute(() -> {
            try {
                String lat = String.format(Locale.US, "%.6f", latitude);
                String lon = String.format(Locale.US, "%.6f", longitude);
                String query = "[out:json][timeout:15];(nwr(around:" + SEARCH_RADIUS_METRES + "," + lat + "," + lon + ")[\"amenity\"=\"recycling\"];nwr(around:"
                        + SEARCH_RADIUS_METRES + "," + lat + "," + lon + ")[\"recycling_type\"=\"centre\"];);out center 60;";
                List<DropPoint> points = parseDropPoints(requestOverpass(query));
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    nearbyPoints = points;
                    if (points.isEmpty()) {
                        locationStatus = "No recycling points are listed within 5 km. Try again later or check your local council.";
                    } else {
                        locationStatus = points.size() + " recycling point" + (points.size() == 1 ? "" : "s") + " found within 5 km.";
                    }
                    updateLocationStatus();
                    renderNearbyPoints(points);
                    sendPointsToMap(points);
                });
            } catch (Exception ex) {
                runOnUiThread(() -> {
                    if (isFinishing()) return;
                    locationStatus = "Could not load nearby points. Check your internet connection and try again.";
                    updateLocationStatus();
                    showNoPointsYet(locationStatus);
                });
            }
        });
    }

    private JSONObject requestOverpass(String query) throws Exception {
        String[] endpoints = {
                "https://overpass.private.coffee/api/interpreter",
                "https://overpass-api.de/api/interpreter"
        };
        Exception lastError = null;
        byte[] data = ("data=" + URLEncoder.encode(query, "UTF-8")).getBytes(StandardCharsets.UTF_8);
        for (String endpoint : endpoints) {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(endpoint).openConnection();
                connection.setRequestMethod("POST");
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(15000);
                connection.setDoOutput(true);
                connection.setRequestProperty("User-Agent", "SmartLocalWasteRecycling/" + BuildConfig.VERSION_NAME + " (student project)");
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded; charset=UTF-8");
                try (OutputStream output = connection.getOutputStream()) {
                    output.write(data);
                }
                int code = connection.getResponseCode();
                if (code < 200 || code >= 300) throw new IllegalStateException("Map data service returned " + code);
                StringBuilder response = new StringBuilder();
                try (InputStream input = connection.getInputStream();
                     BufferedReader reader = new BufferedReader(new InputStreamReader(input, StandardCharsets.UTF_8))) {
                    String line;
                    while ((line = reader.readLine()) != null) response.append(line);
                }
                return new JSONObject(response.toString());
            } catch (Exception ex) {
                lastError = ex;
            } finally {
                if (connection != null) connection.disconnect();
            }
        }
        throw lastError == null ? new IllegalStateException("No nearby-place service is available") : lastError;
    }

    private List<DropPoint> parseDropPoints(JSONObject response) {
        LinkedHashMap<String, DropPoint> unique = new LinkedHashMap<>();
        JSONArray elements = response.optJSONArray("elements");
        if (elements == null) return new ArrayList<>();
        for (int i = 0; i < elements.length(); i++) {
            JSONObject element = elements.optJSONObject(i);
            if (element == null) continue;
            double latitude = element.optDouble("lat", Double.NaN);
            double longitude = element.optDouble("lon", Double.NaN);
            JSONObject center = element.optJSONObject("center");
            if ((Double.isNaN(latitude) || Double.isNaN(longitude)) && center != null) {
                latitude = center.optDouble("lat", Double.NaN);
                longitude = center.optDouble("lon", Double.NaN);
            }
            if (Double.isNaN(latitude) || Double.isNaN(longitude)) continue;
            JSONObject tags = element.optJSONObject("tags");
            if (tags == null) tags = new JSONObject();
            String name = tags.optString("name", "Recycling point").trim();
            if (name.isEmpty()) name = "Recycling point";
            String material = materialSummary(tags);
            String phone = tags.optString("phone", tags.optString("contact:phone", "")).trim();
            String key = element.optString("type", "point") + ":" + element.optLong("id", i);
            unique.put(key, new DropPoint(name, material, phone, latitude, longitude));
        }
        return new ArrayList<>(unique.values());
    }

    private String materialSummary(JSONObject tags) {
        String[] materials = {"paper", "cardboard", "glass", "plastic", "metal", "batteries", "electronics", "clothes", "green_waste", "oil"};
        ArrayList<String> accepted = new ArrayList<>();
        for (String material : materials) {
            if ("yes".equalsIgnoreCase(tags.optString("recycling:" + material, ""))) {
                accepted.add(material.replace('_', ' '));
            }
        }
        if (accepted.isEmpty()) return "Materials not listed";
        return "May accept: " + TextUtils.join(", ", accepted);
    }

    private void renderNearbyPoints(List<DropPoint> points) {
        if (pointsList == null) return;
        pointsList.removeAllViews();
        if (points.isEmpty()) {
            showNoPointsYet("No mapped recycling points were found nearby. The map is still available; nearby listings depend on OpenStreetMap coverage.");
            return;
        }
        for (DropPoint point : points) {
            cardInto(pointsList);
            TextView name = text(point.name, 15, GREEN, true);
            name.setMaxLines(3);
            add(name);
            add(text(point.materials, 12, MUTED, false));
            if (!point.phone.isEmpty()) {
                Button call = button("Call " + point.phone, false);
                call.setMinHeight(dp(44));
                add(call, match());
                call.setOnClickListener(v -> {
                    try { startActivity(new Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", point.phone, null))); }
                    catch (Exception ignored) { toast("No phone dialer is available."); }
                });
            }
            Button directions = button("Directions", false);
            directions.setMinHeight(dp(44));
            add(directions, match());
            directions.setOnClickListener(v -> openDirections(point));
            endCardInto(pointsList);
        }
    }

    private void openDirections(DropPoint point) {
        Uri uri = Uri.parse("geo:" + point.latitude + "," + point.longitude + "?q="
                + point.latitude + "," + point.longitude + "(" + Uri.encode(point.name) + ")");
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, uri));
        } catch (Exception ignored) {
            toast("No maps app is available on this phone.");
        }
    }

    private void sendPointsToMap(List<DropPoint> points) {
        if (!mapReady || mapWebView == null) return;
        try {
            JSONArray array = new JSONArray();
            for (DropPoint point : points) {
                JSONObject item = new JSONObject();
                item.put("name", point.name);
                item.put("materials", point.materials);
                item.put("lat", point.latitude);
                item.put("lon", point.longitude);
                array.put(item);
            }
            mapWebView.evaluateJavascript("window.addPoints && window.addPoints(" + array + ")", null);
        } catch (Exception ignored) {}
    }

    private void showNoPointsYet(String message) {
        if (pointsList == null) return;
        pointsList.removeAllViews();
        TextView status = text(message, 13, MUTED, false);
        status.setPadding(dp(2), dp(10), dp(2), dp(10));
        pointsList.addView(status, match());
    }

    private void updateLocationStatus() {
        if (locationStatusView != null) locationStatusView.setText(locationStatus);
    }

    private void reports() {
        card();
        heading("Report a local collection issue");
        add(text("Please do not include names, phone numbers or home addresses.", 12, MUTED, false));
        space(6);
        Spinner type = new Spinner(this);
        String[] options = {"Missed pickup", "Overflowing bin", "Illegal dumping", "Incorrect information"};
        type.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, options));
        type.setMinimumHeight(dp(48));
        add(type, match());
        EditText location = input("Street or nearby landmark");
        location.setFilters(new InputFilter[]{new InputFilter.LengthFilter(180)});
        add(location, match());
        EditText note = input("Brief description");
        note.setFilters(new InputFilter[]{new InputFilter.LengthFilter(500)});
        note.setMinLines(3);
        note.setSingleLine(false);
        note.setGravity(Gravity.TOP | Gravity.START);
        add(note, match());
        LinearLayout photoActions = new LinearLayout(this);
        Button addPhoto = button(reportPhoto == null ? "Add photo (camera or gallery)" : "Change photo", false);
        photoActions.addView(addPhoto, new LinearLayout.LayoutParams(0, -2, 1));
        add(photoActions, match());
        addPhoto.setOnClickListener(v -> choosePhoto(true));
        reportPhotoPreview = new ImageView(this);
        reportPhotoPreview.setScaleType(ImageView.ScaleType.CENTER_CROP);
        reportPhotoPreview.setContentDescription("Photo attached to the waste report");
        if (reportPhoto != null) {
            reportPhotoPreview.setImageBitmap(reportPhoto);
            LinearLayout.LayoutParams imageParams = match(); imageParams.height = dp(160); add(reportPhotoPreview, imageParams);
        }
        Button attachLocation = button(reportCoordinates.isEmpty() ? "Attach current location (optional)" : "Location attached ✓", false);
        add(attachLocation, match());
        attachLocation.setOnClickListener(v -> {
            if (!Double.isNaN(userLatitude) && !Double.isNaN(userLongitude)) {
                reportCoordinates = String.format(Locale.US, "%.6f,%.6f", userLatitude, userLongitude);
                attachLocation.setText("Location attached ✓");
                return;
            }
            if (!hasLocationPermission()) { requestPermissions(new String[]{Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION}, REQUEST_REPORT_LOCATION); return; }
            toast("Location is not ready yet. Use Drop-offs to refresh your location, then return here.");
        });
        Button submit = button("Save report on this phone", true);
        add(submit, match());
        submit.setOnClickListener(v -> {
            String place = location.getText().toString().trim();
            String description = note.getText().toString().trim();
            if (place.isEmpty() || description.isEmpty()) {
                toast("Add a nearby landmark and a short description.");
                return;
            }
            saveReport(type.getSelectedItem().toString(), place, description);
        });
        add(text("A photo and GPS point are optional. Reports are stored on this phone and synced only if the project server is reachable. No call permission is needed.", 11, MUTED, false));
        endCard();

        card();
        heading("Recent reports");
        renderReports();
        endCard();
    }

    private void saveReport(String type, String location, String note) {
        try {
            JSONArray all = new JSONArray(prefs.getString("reports", "[]"));
            JSONObject report = new JSONObject();
            report.put("type", type);
            report.put("location", location);
            report.put("note", note);
            report.put("ward", selectedWard);
            report.put("votes", 0);
            report.put("status", "Pending");
            report.put("coordinates", reportCoordinates);
            report.put("photo", reportPhotoBase64);
            all.put(0, report);
            prefs.edit().putString("reports", all.toString()).apply();
            toast("Report saved on this phone.");
            show("Reports");
            JSONObject payload = new JSONObject();
            payload.put("type", type);
            payload.put("location", location);
            payload.put("note", note);
            payload.put("ward", selectedWard);
            payload.put("latitude", reportCoordinates.isEmpty() ? JSONObject.NULL : Double.parseDouble(reportCoordinates.split(",")[0]));
            payload.put("longitude", reportCoordinates.isEmpty() ? JSONObject.NULL : Double.parseDouble(reportCoordinates.split(",")[1]));
            payload.put("photoBase64", reportPhotoBase64);
            reportPhoto = null; reportPhotoBase64 = ""; reportCoordinates = "";
            network.execute(() -> postReport(payload));
        } catch (Exception ex) {
            toast("Could not save this report.");
        }
    }

    private void postReport(JSONObject payload) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) new URL(BuildConfig.BACKEND_BASE_URL + "/api/reports").openConnection();
            connection.setRequestMethod("POST");
            connection.setConnectTimeout(900);
            connection.setReadTimeout(900);
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8");
            try (OutputStream out = connection.getOutputStream()) {
                out.write(payload.toString().getBytes(StandardCharsets.UTF_8));
            }
            connection.getResponseCode();
        } catch (Exception ignored) {
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    private void renderReports() {
        try {
            JSONArray reports = new JSONArray(prefs.getString("reports", "[]"));
            if (reports.length() == 0) {
                add(text("No reports yet. You can add the first one above.", 13, MUTED, false));
                return;
            }
            for (int i = 0; i < reports.length(); i++) {
                JSONObject report = reports.getJSONObject(i);
                cardInto(body);
                add(text(report.optString("type") + "  |  " + report.optString("status", "Open"), 14, GREEN, true));
                add(text(report.optString("location") + (report.optString("coordinates").isEmpty() ? "" : " · GPS " + report.optString("coordinates")) + "\n" + report.optString("note"), 12, MUTED, false));
                if (!report.optString("photo").isEmpty()) add(text("Photo attached", 11, MUTED, false));
                Button vote = button("Support  (" + report.optInt("votes") + ")", false);
                add(vote, match());
                final int index = i;
                vote.setOnClickListener(v -> {
                    try {
                        JSONArray list = new JSONArray(prefs.getString("reports", "[]"));
                        JSONObject item = list.getJSONObject(index);
                        item.put("votes", item.optInt("votes") + 1);
                        if (item.optInt("votes") >= 5) item.put("status", "Needs review");
                        prefs.edit().putString("reports", list.toString()).apply();
                        show("Reports");
                    } catch (Exception ignored) {}
                });
                endCardInto(body);
            }
        } catch (Exception ignored) {
            add(text("No reports yet.", 13, MUTED, false));
        }
    }

    private void chooseWard() {
        new android.app.AlertDialog.Builder(this)
                .setTitle("Choose an example area")
                .setItems(new String[]{"Ward 14 - Talwandi (sample)", "Ward 12 - Mahaveer Nagar (sample)"}, (dialog, which) -> {
                    selectedWard = which == 0 ? "Ward 14 - Talwandi" : "Ward 12 - Mahaveer Nagar";
                    selectedLocationName = "";
                    userLatitude = Double.NaN;
                    userLongitude = Double.NaN;
                    prefs.edit().putBoolean("map_location_selected", false).remove("map_lat").remove("map_lon").remove("map_area").apply();
                    if (prefs.getBoolean("reminder", false)) scheduleSampleReminder();
                    show(active);
                })
                .show();
    }

    private int categoryIcon(String value) {
        switch (value) {
            case "Wet": return R.drawable.ic_wet;
            case "Dry": return R.drawable.ic_dry;
            case "Hazardous": return R.drawable.ic_hazardous;
            case "E-waste": return R.drawable.ic_ewaste;
            default: return R.drawable.ic_special;
        }
    }

    private ImageView image(int resource, String description) {
        ImageView view = new ImageView(this);
        view.setImageResource(resource);
        view.setScaleType(ImageView.ScaleType.FIT_CENTER);
        view.setContentDescription(description);
        return view;
    }

    private void notice(String value) {
        TextView note = text(value, 12, Color.rgb(111, 77, 35), false);
        note.setPadding(dp(12), dp(11), dp(12), dp(11));
        note.setBackground(background(Color.rgb(255, 247, 233), 9));
        add(note);
    }

    private void heading(String value) {
        add(text(value, 17, INK, true));
        space(6);
    }

    private void card() {
        cardInto(body);
    }

    private void add(View view) {
        add(view, match());
    }

    private void add(View view, LinearLayout.LayoutParams params) {
        LinearLayout parent = cardStack.isEmpty() ? body : cardStack.peek();
        parent.addView(view, params);
    }

    private void cardInto(LinearLayout into) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(14), dp(14), dp(14), dp(14));
        box.setBackground(background(Color.WHITE, 14));
        LinearLayout.LayoutParams params = match();
        params.bottomMargin = dp(12);
        into.addView(box, params);
        cardStack.push(box);
    }

    private void endCard() {
        endCardInto(body);
    }

    private void endCardInto(LinearLayout into) {
        if (!cardStack.isEmpty()) cardStack.pop();
    }

    private TextView text(String value, int size, int color, boolean bold) {
        TextView view = new TextView(this);
        view.setText(value);
        view.setTextSize(size);
        view.setTextColor(color);
        view.setIncludeFontPadding(true);
        if (bold) view.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        else view.setTypeface(Typeface.create("sans-serif", Typeface.NORMAL));
        view.setLineSpacing(dp(2), 1f);
        return view;
    }

    private Button button(String value, boolean primary) {
        Button view = new Button(this);
        view.setText(value);
        view.setTextSize(13);
        view.setAllCaps(false);
        view.setMinHeight(dp(48));
        view.setPadding(dp(12), dp(8), dp(12), dp(8));
        view.setGravity(Gravity.CENTER);
        view.setTextColor(primary ? Color.WHITE : GREEN);
        view.setBackground(background(primary ? GREEN : Color.rgb(239, 243, 239), 10));
        view.setStateListAnimator(null);
        return view;
    }

    private EditText input(String hint) {
        EditText edit = new EditText(this);
        edit.setSingleLine(true);
        edit.setTextSize(15);
        edit.setHint(hint);
        edit.setPadding(dp(12), dp(8), dp(12), dp(8));
        edit.setMinHeight(dp(50));
        edit.setBackground(background(Color.WHITE, 9));
        edit.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        return edit;
    }

    private GradientDrawable background(int color, int radius) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radius));
        drawable.setStroke(dp(1), LINE);
        return drawable;
    }

    private LinearLayout.LayoutParams match() {
        return new LinearLayout.LayoutParams(-1, -2);
    }

    private void space(int height) {
        View view = new View(this);
        add(view, new LinearLayout.LayoutParams(1, dp(height)));
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    private static class Item {
        final String name;
        final String category;
        final String destination;
        final String instruction;
        final String tip;
        Item(String name, String category, String destination, String instruction, String tip) {
            this.name = name;
            this.category = category;
            this.destination = destination;
            this.instruction = instruction;
            this.tip = tip;
        }
    }

    private static class DropPoint {
        final String name;
        final String materials;
        final String phone;
        final double latitude;
        final double longitude;
        DropPoint(String name, String materials, String phone, double latitude, double longitude) {
            this.name = name;
            this.materials = materials;
            this.phone = phone;
            this.latitude = latitude;
            this.longitude = longitude;
        }
    }
}
