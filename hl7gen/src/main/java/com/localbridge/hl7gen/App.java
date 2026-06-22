package com.localbridge.hl7gen;

import com.localbridge.hl7gen.engine.*;
import com.localbridge.hl7gen.model.*;
import com.localbridge.hl7gen.sender.MLLPSender;
import com.localbridge.hl7gen.viewer.HL7MessageViewer;
import javafx.application.Application;
import javafx.application.Platform;
import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.concurrent.Task;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;

import java.io.*;
import java.time.*;
import java.time.format.*;
import java.util.*;
import java.util.HashMap;
import java.util.function.Function;

public class App extends Application {

    // ── State ─────────────────────────────────────────────────────────────────
    private TestRunConfig        config      = TestRunConfig.builder().build();
    private List<ScenarioResult> results     = new ArrayList<>();
    private ProviderPool         providerPool;
    private ContinuousTestRunner continuousRunner;

    // ── UI: status ────────────────────────────────────────────────────────────
    private Label       statusLabel;
    private ProgressBar progressBar;
    private Button      generateBtn, exportBtn, clearBtn, sendBtn;
    private Label       statsLabel;

    // ── UI: MLLP config ───────────────────────────────────────────────────────
    private TextField   mllpHostField, mllpPortField;

    // ── UI: Continuous Mode ───────────────────────────────────────────────────
    private CheckBox     continuousModeCheckbox;
    private Spinner<Integer> targetDurationSpinner;
    private Button       stopContinuousBtn;
    private Label        continuousStatsLabel;

    // ── UI: config ────────────────────────────────────────────────────────────
    private TextField        facilityNameField, facilityIdField;
    private TextField        sendingAppField, receivingAppField, receivingFacilityField;
    private ComboBox<String> hl7VersionBox;
    private Spinner<Integer> providerCountSpinner, scenarioCountSpinner, nk1CountSpinner;
    private DatePicker       startDatePicker, endDatePicker;
    private CheckBox         inclPv2, inclRol, inclNk1, inclGt1;
    private CheckBox         rolAt, rolRp, rolCp, rolAd, rolOr;
    private TextField        seedField;
    private final Map<ScenarioType, Slider> mixSliders = new LinkedHashMap<>();

    // ── UI: results ───────────────────────────────────────────────────────────
    private TableView<Provider> providerTable;
    private TreeView<String>    scenarioTree;
    private final Map<TreeItem<String>, String> treeItemMessages = new HashMap<>();
    private HL7MessageViewer    hl7Viewer;

    // =========================================================================
    @Override
    public void start(Stage stage) {
        stage.setTitle("LocalBridge HL7 Test Generator");
        stage.setWidth(1380);
        stage.setHeight(860);
        stage.setMinWidth(1000);
        stage.setMinHeight(660);

        BorderPane root = new BorderPane();
        root.setTop(buildHeader());
        root.setCenter(buildCenter());
        root.setBottom(buildStatusBar());

        Scene scene = new Scene(root);
        scene.getStylesheets().add(
            Objects.requireNonNull(getClass().getResource("/css/dark.css")).toExternalForm());
        stage.setScene(scene);
        stage.show();
    }

    // ── Header ────────────────────────────────────────────────────────────────
    private HBox buildHeader() {
        HBox bar = new HBox(12);
        bar.setId("header-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        Label title = new Label("LocalBridge HL7 Test Generator");
        title.setId("app-title");
        Label sub = new Label("Scenario-driven HL7 v2.x message generation  ·  LocalBridge Healthcare Integration");
        sub.setId("app-subtitle");

        statsLabel = new Label();
        statsLabel.setStyle("-fx-text-fill: #6c7086; -fx-font-size: 12px;");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        bar.getChildren().addAll(new VBox(2, title, sub), spacer, statsLabel);
        return bar;
    }

    // ── Center ────────────────────────────────────────────────────────────────
    private SplitPane buildCenter() {
        SplitPane split = new SplitPane(buildConfigPanel(), buildResultsPanel());
        split.setDividerPositions(0.26);
        SplitPane.setResizableWithParent(split.getItems().get(0), false);
        return split;
    }

    // =========================================================================
    // LEFT — Configuration
    // =========================================================================
    private VBox buildConfigPanel() {
        ScrollPane scroll = new ScrollPane();
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.getStyleClass().add("config-scroll");

        VBox content = new VBox(
            sec("FACILITY"),      buildFacility(),
            sec("PROVIDER POOL"), buildProviders(),
            sec("SCENARIOS"),     buildScenarios(),
            sec("SCENARIO MIX"),  buildMix(),
            sec("SEGMENTS"),      buildSegments(),
            sec("OPTIONS"),       buildOptions(),
            sec("MLLP SENDER"),   buildMLLPConfig(),
            sec("CONTINUOUS MODE"), buildContinuousConfig()
        );
        content.setStyle("-fx-padding: 0 0 20 0;");
        scroll.setContent(content);

        VBox panel = new VBox(scroll);
        VBox.setVgrow(scroll, Priority.ALWAYS);
        panel.setId("config-panel");
        return panel;
    }

    private Label sec(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-label");
        return l;
    }

    private GridPane buildFacility() {
        GridPane g = grid();
        facilityNameField      = tf(config.getFacilityName());
        facilityIdField        = tf(config.getFacilityId());
        sendingAppField        = tf(config.getSendingApplication());
        receivingAppField      = tf(config.getReceivingApplication());
        receivingFacilityField = tf(config.getReceivingFacility());
        hl7VersionBox = new ComboBox<>(FXCollections.observableArrayList(
            "2.3","2.4","2.5","2.5.1","2.6","2.7","2.8"));
        hl7VersionBox.setValue(config.getHl7Version());
        hl7VersionBox.setMaxWidth(Double.MAX_VALUE);
        row(g,0,"Facility Name",  facilityNameField);
        row(g,1,"Facility ID",    facilityIdField);
        row(g,2,"Sending App",    sendingAppField);
        row(g,3,"Receiving App",  receivingAppField);
        row(g,4,"Recv Facility",  receivingFacilityField);
        row(g,5,"HL7 Version",    hl7VersionBox);
        return g;
    }

    private GridPane buildProviders() {
        GridPane g = grid();
        providerCountSpinner = spin(1, 200, config.getProviderCount());
        row(g, 0, "Provider Count", providerCountSpinner);
        return g;
    }

    private GridPane buildScenarios() {
        GridPane g = grid();
        scenarioCountSpinner = spin(1, 50000, config.getScenarioCount());
        startDatePicker = new DatePicker(config.getStartDate().toLocalDate());
        endDatePicker   = new DatePicker(config.getEndDate().toLocalDate());
        startDatePicker.setMaxWidth(Double.MAX_VALUE);
        endDatePicker.setMaxWidth(Double.MAX_VALUE);
        row(g,0,"Scenario Count", scenarioCountSpinner);
        row(g,1,"Start Date",     startDatePicker);
        row(g,2,"End Date",       endDatePicker);
        return g;
    }

    private VBox buildMix() {
        VBox box = new VBox(5);
        box.setStyle("-fx-padding: 4 16 8 16;");
        for (ScenarioType type : ScenarioType.values()) {
            double w = config.getScenarioMix().getOrDefault(type, 0.01);
            Slider slider = new Slider(0, 1, w);
            HBox.setHgrow(slider, Priority.ALWAYS);
            Label nameLbl = new Label(type.getDisplayName());
            nameLbl.setStyle("-fx-text-fill: #a6adc8; -fx-font-size: 12px;");
            nameLbl.setMinWidth(175);
            Label valLbl = new Label(pct(w));
            valLbl.setStyle("-fx-text-fill: #4e9af1; -fx-font-size: 11px; -fx-min-width: 40px;");
            slider.valueProperty().addListener((o,ov,nv) -> valLbl.setText(pct(nv.doubleValue())));
            mixSliders.put(type, slider);
            box.getChildren().add(new HBox(8, nameLbl, slider, valLbl));
        }
        return box;
    }

    private GridPane buildSegments() {
        GridPane g = grid();
        inclPv2 = cb("Include PV2",              config.isIncludePv2());
        inclRol = cb("Include ROL",              config.isIncludeRol());
        inclNk1 = cb("Include NK1 (Next of Kin)",config.isIncludeNk1());
        inclGt1 = cb("Include GT1 (Guarantor)",  config.isIncludeGt1());
        nk1CountSpinner = spin(1, 3, config.getNk1Count());
        nk1CountSpinner.setMaxWidth(Double.MAX_VALUE);
        nk1CountSpinner.disableProperty().bind(inclNk1.selectedProperty().not());

        List<String> curRoles = config.getRolRoles();
        rolAt = cb("AT – Attending",  curRoles.contains("AT"));
        rolRp = cb("RP – Referring",  curRoles.contains("RP"));
        rolCp = cb("CP – Consulting", curRoles.contains("CP"));
        rolAd = cb("AD – Admitting",  curRoles.contains("AD"));
        rolOr = cb("OR – Ordering",   curRoles.contains("OR"));
        VBox rolBox = new VBox(4, rolAt, rolRp, rolCp, rolAd, rolOr);
        rolBox.disableProperty().bind(inclRol.selectedProperty().not());

        int r = 0;
        row(g, r++, "PV2 Segment", inclPv2);
        row(g, r++, "ROL Segment", inclRol);
        row(g, r++, "ROL Roles",   rolBox);
        row(g, r++, "NK1 Segment", inclNk1);
        row(g, r++, "NK1 Count",   nk1CountSpinner);
        row(g, r,   "GT1 Segment", inclGt1);
        return g;
    }

    private GridPane buildOptions() {
        GridPane g = grid();
        seedField = tf("(random)");
        seedField.setPromptText("Integer seed or leave blank");
        row(g, 0, "Random Seed", seedField);
        return g;
    }

    private GridPane buildMLLPConfig() {
        GridPane g = grid();
        mllpHostField = tf("localhost");
        mllpHostField.setPromptText("MLLP server hostname or IP");
        mllpPortField = tf("2575");
        mllpPortField.setPromptText("MLLP port (e.g., 2575)");
        row(g, 0, "MLLP Host", mllpHostField);
        row(g, 1, "MLLP Port", mllpPortField);
        return g;
    }

    private GridPane buildContinuousConfig() {
        GridPane g = grid();

        continuousModeCheckbox = new CheckBox("Enable Continuous Mode");
        continuousModeCheckbox.setSelected(false);
        continuousModeCheckbox.setStyle("-fx-text-fill: #cdd6f4;");

        targetDurationSpinner = spin(1, 1440, 60);
        targetDurationSpinner.disableProperty().bind(continuousModeCheckbox.selectedProperty().not());

        continuousStatsLabel = new Label("");
        continuousStatsLabel.setStyle("-fx-text-fill: #a6adc8; -fx-font-size: 11px; -fx-wrap-text: true;");
        continuousStatsLabel.setMaxWidth(Double.MAX_VALUE);

        row(g, 0, "", continuousModeCheckbox);
        row(g, 1, "Target Duration (min)", targetDurationSpinner);
        row(g, 2, "Status", continuousStatsLabel);

        return g;
    }

    // =========================================================================
    // RIGHT — Results (TabPane)
    // =========================================================================
    private TabPane buildResultsPanel() {
        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.getTabs().addAll(buildProvidersTab(), buildScenariosTab(), buildLegendTab());
        return tabs;
    }

    // ── Tab 1: Provider Pool ──────────────────────────────────────────────────
    private Tab buildProvidersTab() {
        Tab tab = new Tab("Provider Pool");
        providerTable = new TableView<>();
        providerTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        providerTable.setPlaceholder(new Label("Generate a test run to view the provider pool."));
        providerTable.getColumns().addAll(
            tcol("Name",        200, p -> p.getFullName()),
            tcol("NPI",         120, p -> p.getNpi()),
            tcol("DEA",         100, p -> p.getDea() != null ? p.getDea() : "—"),
            tcol("Credentials",  90, p -> p.getCredentials()),
            tcol("Specialty",   180, p -> p.getSpecialty()),
            tcol("Department",  160, p -> p.getDepartment())
        );
        tab.setContent(providerTable);
        return tab;
    }

    // ── Tab 2: Scenarios + HL7 Viewer (split) ────────────────────────────────
    private Tab buildScenariosTab() {
        Tab tab = new Tab("Scenarios & Messages");

        // Scenario tree (top half)
        scenarioTree = new TreeView<>();
        scenarioTree.setShowRoot(false);
        scenarioTree.setRoot(new TreeItem<>("root"));
        // setPlaceholder not available on TreeView — handled via empty root

        // HL7 viewer (bottom half)
        hl7Viewer = new HL7MessageViewer();

        // Wire tree selection → viewer
        scenarioTree.getSelectionModel().selectedItemProperty().addListener((obs, old, item) -> {
            if (item != null && item.isLeaf() && treeItemMessages.containsKey(item)) {
                hl7Viewer.displayMessage(treeItemMessages.get(item));
            } else if (item != null && !item.isLeaf()) {
                hl7Viewer.clear();
            }
        });

        // Vertical split: tree on top, viewer on bottom
        SplitPane vSplit = new SplitPane();
        vSplit.setOrientation(Orientation.VERTICAL);

        // Tree in a VBox with label
        Label treeLabel = new Label("Scenarios");
        treeLabel.setStyle("-fx-text-fill: #6c7086; -fx-font-size: 11px; -fx-padding: 6 8 4 8;");
        VBox treeBox = new VBox(treeLabel, scenarioTree);
        VBox.setVgrow(scenarioTree, Priority.ALWAYS);
        treeBox.setStyle("-fx-background-color: #181926;");

        // Viewer with label
        Label viewerLabel = new Label("HL7 Message Viewer  ·  Hover or click any field for its definition");
        viewerLabel.setStyle("-fx-text-fill: #6c7086; -fx-font-size: 11px; " +
                             "-fx-padding: 6 8 4 8; -fx-background-color: #181926;" +
                             "-fx-border-color: #313244; -fx-border-width: 1 0 0 0;");
        VBox viewerBox = new VBox(viewerLabel, hl7Viewer);
        VBox.setVgrow(hl7Viewer, Priority.ALWAYS);

        vSplit.getItems().addAll(treeBox, viewerBox);
        vSplit.setDividerPositions(0.38);
        tab.setContent(vSplit);
        return tab;
    }

    // ── Tab 3: Segment / Field Legend ────────────────────────────────────────
    private Tab buildLegendTab() {
        Tab tab = new Tab("HL7 Reference");
        tab.setContent(buildLegendContent());
        return tab;
    }

    private ScrollPane buildLegendContent() {
        VBox content = new VBox(4);
        content.setStyle("-fx-padding: 16; -fx-background-color: #1e2030;");

        Label title = new Label("HL7 v2.x Segment Reference");
        title.setStyle("-fx-text-fill: #cdd6f4; -fx-font-size: 16px; -fx-font-weight: bold; -fx-padding: 0 0 12 0;");
        content.getChildren().add(title);

        // One accordion per segment
        Accordion accordion = new Accordion();
        accordion.setStyle("-fx-background-color: transparent;");

        com.localbridge.hl7gen.viewer.HL7Definitions.getAllSegments().forEach((segId, segDef) -> {
            TitledPane pane = buildSegmentPane(segId, segDef);
            accordion.getPanes().add(pane);
        });

        content.getChildren().add(accordion);

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setStyle("-fx-background-color: #1e2030; -fx-background: #1e2030;");
        return scroll;
    }

    private TitledPane buildSegmentPane(String segId,
                                         com.localbridge.hl7gen.viewer.HL7SegmentDef segDef) {
        // Title
        HBox titleBox = new HBox(10);
        titleBox.setAlignment(Pos.CENTER_LEFT);
        Label idLbl = new Label(segId);
        idLbl.setStyle("-fx-font-weight: bold; -fx-font-family: 'DejaVu Sans Mono'; " +
                       "-fx-font-size: 13px;");
        idLbl.getStyleClass().add(segDef.categoryStyleClass() + "-id");
        Label nameLbl = new Label(segDef.getName());
        nameLbl.setStyle("-fx-text-fill: #a6adc8; -fx-font-size: 12px;");
        titleBox.getChildren().addAll(idLbl, nameLbl);

        // Content: description + field table
        VBox body = new VBox(8);
        body.setStyle("-fx-padding: 8 12; -fx-background-color: #181926;");

        Label desc = new Label(segDef.getDescription());
        desc.setStyle("-fx-text-fill: #a6adc8; -fx-font-size: 12px;");
        desc.setWrapText(true);
        body.getChildren().add(desc);

        // Field table
        TableView<com.localbridge.hl7gen.viewer.HL7FieldDef> fieldTable = new TableView<>();
        fieldTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        fieldTable.setStyle("-fx-font-size: 12px;");
        fieldTable.setPrefHeight(200);

        TableColumn<com.localbridge.hl7gen.viewer.HL7FieldDef,String> posCol = new TableColumn<>("#");
        posCol.setCellValueFactory(p -> new SimpleStringProperty(String.valueOf(p.getValue().getPosition())));
        posCol.setPrefWidth(40);

        TableColumn<com.localbridge.hl7gen.viewer.HL7FieldDef,String> nameCol = new TableColumn<>("Field Name");
        nameCol.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().getName()));
        nameCol.setPrefWidth(200);

        TableColumn<com.localbridge.hl7gen.viewer.HL7FieldDef,String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().getDataType()));
        typeCol.setPrefWidth(60);

        TableColumn<com.localbridge.hl7gen.viewer.HL7FieldDef,String> optCol = new TableColumn<>("Opt");
        optCol.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().getOptionality()));
        optCol.setPrefWidth(40);

        TableColumn<com.localbridge.hl7gen.viewer.HL7FieldDef,String> descCol = new TableColumn<>("Description");
        descCol.setCellValueFactory(p -> new SimpleStringProperty(p.getValue().getDescription()));
        descCol.setPrefWidth(400);

        fieldTable.getColumns().addAll(posCol, nameCol, typeCol, optCol, descCol);

        // Collect fields in order
        ObservableList<com.localbridge.hl7gen.viewer.HL7FieldDef> fieldItems =
            FXCollections.observableArrayList();
        for (int i = 1; i <= 60; i++) {
            com.localbridge.hl7gen.viewer.HL7FieldDef fd = segDef.getField(i);
            if (fd != null) fieldItems.add(fd);
        }
        fieldTable.setItems(fieldItems);
        fieldTable.setPrefHeight(Math.min(240, 36 + fieldItems.size() * 26));
        body.getChildren().add(fieldTable);

        TitledPane pane = new TitledPane();
        pane.setGraphic(titleBox);
        pane.setText("");
        pane.setContent(body);
        pane.setExpanded(false);
        pane.setStyle("-fx-background-color: #1e2030; -fx-border-color: #313244;");
        return pane;
    }

    // =========================================================================
    // STATUS BAR
    // =========================================================================
    private HBox buildStatusBar() {
        HBox bar = new HBox(10);
        bar.setId("status-bar");
        bar.setAlignment(Pos.CENTER_LEFT);

        generateBtn = new Button("▶  Generate");
        generateBtn.getStyleClass().add("btn-primary");
        generateBtn.setOnAction(e -> runGeneration());

        exportBtn = new Button("⬇  Export");
        exportBtn.setDisable(true);
        exportBtn.setOnAction(e -> exportMessages());

        sendBtn = new Button("⬆  Send via MLLP");
        sendBtn.setDisable(true);
        sendBtn.setOnAction(e -> sendViaMLLP());

        clearBtn = new Button("✕  Clear");
        clearBtn.getStyleClass().add("btn-danger");
        clearBtn.setOnAction(e -> clearResults());

        progressBar = new ProgressBar(0);
        progressBar.setPrefWidth(220);
        progressBar.setVisible(false);

        statusLabel = new Label("Ready");
        statusLabel.setId("status-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        bar.getChildren().addAll(generateBtn, exportBtn, sendBtn, clearBtn,
                                  spacer, progressBar, statusLabel);
        return bar;
    }

    // =========================================================================
    // GENERATION
    // =========================================================================
    private void runGeneration() {
        applyConfigFromUI();

        // Check if continuous mode is enabled
        if (continuousModeCheckbox.isSelected()) {
            runContinuousMode();
            return;
        }

        // Standard batch generation
        generateBtn.setDisable(true);
        exportBtn.setDisable(true);
        progressBar.setProgress(0);
        progressBar.setVisible(true);
        clearResults();
        status("Building...", "running");

        Task<List<ScenarioResult>> task = new Task<>() {
            @Override
            protected List<ScenarioResult> call() {
                TestRun run = new TestRun(config);
                providerPool = run.providerPool;
                Platform.runLater(() -> populateProviderTable());
                int total = config.getScenarioCount();
                return run.execute(i -> {
                    updateProgress(i, total);
                    updateMessage("Scenario " + i + " / " + total);
                });
            }
        };

        task.progressProperty().addListener((o,ov,nv) ->
            Platform.runLater(() -> progressBar.setProgress(nv.doubleValue())));
        task.messageProperty().addListener((o,ov,nv) ->
            Platform.runLater(() -> status(nv, "running")));

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            results = task.getValue();
            populateScenarioTree();
            updateStats();
            generateBtn.setDisable(false);
            exportBtn.setDisable(false);
            sendBtn.setDisable(false);
            progressBar.setProgress(1.0);
            int msgs = results.stream().mapToInt(ScenarioResult::getMessageCount).sum();
            status("Done — " + results.size() + " scenarios · " + msgs + " messages", "done");
        }));

        task.setOnFailed(e -> Platform.runLater(() -> {
            generateBtn.setDisable(false);
            progressBar.setVisible(false);
            status("Error: " + task.getException().getMessage(), "error");
            task.getException().printStackTrace();
        }));

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    private void applyConfigFromUI() {
        config.setFacilityName(facilityNameField.getText());
        config.setFacilityId(facilityIdField.getText());
        config.setSendingApplication(sendingAppField.getText());
        config.setReceivingApplication(receivingAppField.getText());
        config.setReceivingFacility(receivingFacilityField.getText());
        config.setHl7Version(hl7VersionBox.getValue());
        config.setProviderCount(providerCountSpinner.getValue());
        config.setScenarioCount(scenarioCountSpinner.getValue());
        config.setStartDate(startDatePicker.getValue().atTime(7, 0));
        config.setEndDate(endDatePicker.getValue().atTime(22, 0));
        config.setIncludePv2(inclPv2.isSelected());
        config.setIncludeRol(inclRol.isSelected());
        config.setIncludeNk1(inclNk1.isSelected());
        config.setNk1Count(nk1CountSpinner.getValue());
        config.setIncludeGt1(inclGt1.isSelected());

        List<String> roles = new ArrayList<>();
        if (rolAt.isSelected()) roles.add("AT");
        if (rolRp.isSelected()) roles.add("RP");
        if (rolCp.isSelected()) roles.add("CP");
        if (rolAd.isSelected()) roles.add("AD");
        if (rolOr.isSelected()) roles.add("OR");
        if (roles.isEmpty()) roles.add("AT");
        config.setRolRoles(roles);

        Map<ScenarioType,Double> mix = new LinkedHashMap<>();
        double total = mixSliders.values().stream().mapToDouble(Slider::getValue).sum();
        if (total == 0) total = 1;
        for (var e : mixSliders.entrySet()) mix.put(e.getKey(), e.getValue().getValue() / total);
        config.setScenarioMix(mix);

        try { config.setSeed(Long.parseLong(seedField.getText().trim())); }
        catch (NumberFormatException ex) { config.setSeed(null); }

        // Continuous mode settings
        config.setContinuousModeEnabled(continuousModeCheckbox.isSelected());
        config.setContinuousTargetDurationMinutes(targetDurationSpinner.getValue());
    }

    private void populateProviderTable() {
        if (providerPool == null) return;
        providerTable.setItems(FXCollections.observableArrayList(providerPool.getProviders()));
    }

    private void populateScenarioTree() {
        treeItemMessages.clear();
        TreeItem<String> root = new TreeItem<>("root");
        for (ScenarioResult sr : results) {
            TreeItem<String> scenarioNode = new TreeItem<>(sr.summaryLine());
            for (int i = 0; i < sr.getTimeline().size(); i++) {
                TimelineEvent ev = sr.getTimeline().get(i);
                String msgText   = i < sr.getMessages().size() ? sr.getMessages().get(i) : "";
                String label     = "  " + ev.label() + "  [" + ev.displayTimestamp() + "]";
                TreeItem<String> msgNode = new TreeItem<>(label);
                treeItemMessages.put(msgNode, msgText);
                scenarioNode.getChildren().add(msgNode);
            }
            root.getChildren().add(scenarioNode);
        }
        scenarioTree.setRoot(root);
    }

    private void updateStats() {
        int msgs = results.stream().mapToInt(ScenarioResult::getMessageCount).sum();
        int prov = providerPool != null ? providerPool.size() : 0;
        statsLabel.setText(prov + " providers  ·  " + results.size() + " scenarios  ·  " + msgs + " messages");
    }

    // =========================================================================
    // CONTINUOUS TEST MODE
    // =========================================================================

    private void runContinuousMode() {
        // Validate MLLP configuration
        String host = mllpHostField.getText().trim();
        String portStr = mllpPortField.getText().trim();

        if (host.isEmpty() || portStr.isEmpty()) {
            showAlert("MLLP Configuration Required",
                     "Continuous mode requires MLLP host and port configuration.",
                     Alert.AlertType.WARNING);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portStr);
            if (port < 1 || port > 65535) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showAlert("Invalid Port",
                     "Port must be a number between 1 and 65535.",
                     Alert.AlertType.ERROR);
            return;
        }

        // Disable controls
        generateBtn.setDisable(true);
        exportBtn.setDisable(true);
        sendBtn.setDisable(true);
        clearBtn.setDisable(true);
        continuousModeCheckbox.setDisable(true);
        progressBar.setVisible(true);
        progressBar.setProgress(-1); // Indeterminate

        // Clear previous results
        clearResults();

        // Create MLLP sender
        MLLPSender mllpSender = new MLLPSender(host, port, 10000);

        // Test connection
        if (!mllpSender.testConnection()) {
            showAlert("Connection Failed",
                     "Cannot connect to MLLP server at " + host + ":" + port,
                     Alert.AlertType.ERROR);
            enableControlsAfterContinuous();
            return;
        }

        // Create and configure continuous test runner
        continuousRunner = new ContinuousTestRunner(config, mllpSender);
        continuousRunner.setCallbacks(
            this::onScenarioGenerated,      // Scenario callback
            this::onContinuousStatsUpdate,  // Stats callback
            this::onContinuousStatusUpdate  // Status callback
        );

        // Create stop button
        if (stopContinuousBtn == null) {
            stopContinuousBtn = new Button("⏹ Stop Continuous Test");
            stopContinuousBtn.getStyleClass().add("btn-danger");
            stopContinuousBtn.setOnAction(e -> stopContinuousMode());
        }

        // Add stop button to status bar temporarily
        HBox statusBar = (HBox) generateBtn.getParent();
        if (!statusBar.getChildren().contains(stopContinuousBtn)) {
            statusBar.getChildren().add(1, stopContinuousBtn);
        }

        // Start continuous mode
        status("Starting continuous test mode...", "running");
        continuousRunner.start();
    }

    private void stopContinuousMode() {
        if (continuousRunner != null && continuousRunner.isRunning()) {
            continuousRunner.stop();
            status("Stopping continuous mode...", "running");
        }
    }

    private void onScenarioGenerated(ScenarioResult scenario) {
        Platform.runLater(() -> {
            // Add to results (limit to last 500)
            results.add(scenario);
            if (results.size() > 500) {
                results.remove(0);
            }

            // Add to tree view
            addScenarioToTree(scenario);

            // Update provider pool if first scenario
            if (providerPool == null && continuousRunner != null) {
                providerPool = continuousRunner.getProviderPool();
                populateProviderTable();
            }
        });
    }

    private void addScenarioToTree(ScenarioResult scenario) {
        TreeItem<String> root = scenarioTree.getRoot();
        if (root == null) {
            root = new TreeItem<>("root");
            scenarioTree.setRoot(root);
        }

        TreeItem<String> scenarioNode = new TreeItem<>(scenario.summaryLine());
        for (int i = 0; i < scenario.getTimeline().size(); i++) {
            TimelineEvent ev = scenario.getTimeline().get(i);
            String msgText = i < scenario.getMessages().size() ? scenario.getMessages().get(i) : "";
            String label = "  " + ev.label() + "  [" + ev.displayTimestamp() + "]";
            TreeItem<String> msgNode = new TreeItem<>(label);
            treeItemMessages.put(msgNode, msgText);
            scenarioNode.getChildren().add(msgNode);
        }
        root.getChildren().add(scenarioNode);

        // Limit tree size (keep last 100 scenarios visible)
        while (root.getChildren().size() > 100) {
            root.getChildren().remove(0);
        }
    }

    private void onContinuousStatsUpdate(ContinuousTestStats stats) {
        Platform.runLater(() -> {
            // Update status label
            String statsText = String.format(
                "Generated: %d scenarios | Sent: %d | Queued: %d | Failed: %d | Rate: %.1f msg/min",
                stats.getScenariosGenerated(),
                stats.getMessagesSent(),
                stats.getMessagesQueued(),
                stats.getMessagesFailed(),
                stats.getMessagesPerMinute()
            );
            continuousStatsLabel.setText(statsText);

            // Update main stats
            updateStats();

            // Update progress based on time
            if (stats.getTargetDurationMinutes() > 0) {
                double progress = (double) stats.getElapsedTime().toMinutes() /
                                 stats.getTargetDurationMinutes();
                progressBar.setProgress(Math.min(1.0, progress));
            }

            // Check if complete
            if (stats.isComplete()) {
                enableControlsAfterContinuous();
                showAlert("Continuous Test Complete",
                         stats.getSummary(),
                         Alert.AlertType.INFORMATION);
            }
        });
    }

    private void onContinuousStatusUpdate(String statusMessage) {
        Platform.runLater(() -> {
            status(statusMessage, "running");
        });
    }

    private void enableControlsAfterContinuous() {
        Platform.runLater(() -> {
            generateBtn.setDisable(false);
            exportBtn.setDisable(false);
            sendBtn.setDisable(false);
            clearBtn.setDisable(false);
            continuousModeCheckbox.setDisable(false);
            progressBar.setVisible(false);

            // Remove stop button
            if (stopContinuousBtn != null) {
                HBox statusBar = (HBox) generateBtn.getParent();
                statusBar.getChildren().remove(stopContinuousBtn);
            }
        });
    }

    // =========================================================================
    // FILE EXPORT
    // =========================================================================

    private void exportMessages() {
        if (results.isEmpty()) return;
        FileChooser fc = new FileChooser();
        fc.setTitle("Export HL7 Messages");
        fc.getExtensionFilters().addAll(
            new FileChooser.ExtensionFilter("HL7 Files (*.hl7)","*.hl7"),
            new FileChooser.ExtensionFilter("Text Files (*.txt)","*.txt"));
        fc.setInitialFileName("hl7_export_" +
            LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE) + ".hl7");
        File file = fc.showSaveDialog(generateBtn.getScene().getWindow());
        if (file == null) return;
        try (PrintWriter pw = new PrintWriter(new FileWriter(file))) {
            for (ScenarioResult sr : results) {
                for (String msg : sr.getMessages()) {
                    pw.print("\u000B");  // VT (vertical tab) - HL7 MLLP start block
                    pw.print(msg);       // Message with CR segment separators
                    pw.print("\u001C");  // FS (file separator) - HL7 MLLP end block
                    pw.print("\r");      // CR after end block
                }
            }
            status("Exported to " + file.getName(), "done");
        } catch (IOException e) {
            status("Export failed: " + e.getMessage(), "error");
        }
    }

    private void sendViaMLLP() {
        if (results.isEmpty()) return;

        String host = mllpHostField.getText().trim();
        String portStr = mllpPortField.getText().trim();

        if (host.isEmpty() || portStr.isEmpty()) {
            showAlert("MLLP Configuration Required",
                     "Please specify both MLLP host and port in the configuration panel.",
                     Alert.AlertType.WARNING);
            return;
        }

        int port;
        try {
            port = Integer.parseInt(portStr);
            if (port < 1 || port > 65535) {
                throw new NumberFormatException();
            }
        } catch (NumberFormatException e) {
            showAlert("Invalid Port",
                     "Port must be a number between 1 and 65535.",
                     Alert.AlertType.ERROR);
            return;
        }

        // Collect all messages
        List<String> messages = new ArrayList<>();
        for (ScenarioResult sr : results) {
            messages.addAll(sr.getMessages());
        }

        // Confirm with user
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Send Messages via MLLP");
        confirm.setHeaderText("Send " + messages.size() + " message(s) to " + host + ":" + port + "?");
        confirm.setContentText("This will transmit all generated HL7 messages using MLLP protocol.\n\n" +
                              "Make sure the receiving system is ready to accept connections.");
        if (confirm.showAndWait().orElse(ButtonType.CANCEL) != ButtonType.OK) {
            return;
        }

        sendBtn.setDisable(true);
        generateBtn.setDisable(true);
        exportBtn.setDisable(true);
        progressBar.setProgress(0);
        progressBar.setVisible(true);
        status("Sending messages...", "running");

        Task<MLLPSender.SendResult> task = new Task<>() {
            @Override
            protected MLLPSender.SendResult call() {
                MLLPSender sender = new MLLPSender(host, port, 10000);

                // Test connection first
                updateMessage("Testing connection...");
                if (!sender.testConnection()) {
                    throw new RuntimeException("Cannot connect to " + host + ":" + port);
                }

                updateMessage("Sending messages...");
                int total = messages.size();
                int successCount = 0;
                List<String> errors = new ArrayList<>();

                for (int i = 0; i < messages.size(); i++) {
                    try {
                        sender.sendMessage(messages.get(i));
                        successCount++;
                        updateProgress(i + 1, total);
                        updateMessage("Sent " + (i + 1) + " / " + total + " messages");
                    } catch (IOException e) {
                        errors.add("Message " + (i + 1) + ": " + e.getMessage());
                    }
                }

                return new MLLPSender.SendResult(successCount, total, errors);
            }
        };

        task.progressProperty().addListener((o,ov,nv) ->
            Platform.runLater(() -> progressBar.setProgress(nv.doubleValue())));
        task.messageProperty().addListener((o,ov,nv) ->
            Platform.runLater(() -> status(nv, "running")));

        task.setOnSucceeded(e -> Platform.runLater(() -> {
            MLLPSender.SendResult result = task.getValue();
            sendBtn.setDisable(false);
            generateBtn.setDisable(false);
            exportBtn.setDisable(false);
            progressBar.setProgress(1.0);

            if (result.isFullSuccess()) {
                status(result.getSummary(), "done");
                showAlert("Send Successful",
                         result.getSummary() + " to " + host + ":" + port,
                         Alert.AlertType.INFORMATION);
            } else {
                status(result.getSummary(), "error");
                StringBuilder msg = new StringBuilder(result.getSummary() + "\n\nErrors:\n");
                for (String error : result.getErrors()) {
                    msg.append("• ").append(error).append("\n");
                }
                showAlert("Send Completed with Errors", msg.toString(), Alert.AlertType.WARNING);
            }
        }));

        task.setOnFailed(e -> Platform.runLater(() -> {
            sendBtn.setDisable(false);
            generateBtn.setDisable(false);
            exportBtn.setDisable(false);
            progressBar.setVisible(false);
            String errorMsg = task.getException().getMessage();
            status("Send failed: " + errorMsg, "error");
            showAlert("Send Failed", errorMsg, Alert.AlertType.ERROR);
        }));

        Thread t = new Thread(task);
        t.setDaemon(true);
        t.start();
    }

    private void clearResults() {
        results.clear();
        if (scenarioTree  != null) scenarioTree.setRoot(new TreeItem<>("root"));
        if (providerTable != null) providerTable.setItems(FXCollections.emptyObservableList());
        if (hl7Viewer     != null) hl7Viewer.clear();
        if (statsLabel    != null) statsLabel.setText("");
        if (exportBtn     != null) exportBtn.setDisable(true);
        if (sendBtn       != null) sendBtn.setDisable(true);
        if (progressBar   != null) { progressBar.setVisible(false); progressBar.setProgress(0); }
    }

    private void status(String msg, String cls) {
        statusLabel.setText(msg);
        statusLabel.getStyleClass().removeAll("running","done","error");
        if (!cls.isEmpty()) statusLabel.getStyleClass().add(cls);
    }

    // =========================================================================
    // UI Helpers
    // =========================================================================
    private GridPane grid() {
        GridPane g = new GridPane();
        g.getStyleClass().add("config-grid");
        ColumnConstraints c1 = new ColumnConstraints(115, 125, 140);
        c1.setHalignment(HPos.RIGHT);
        ColumnConstraints c2 = new ColumnConstraints();
        c2.setHgrow(Priority.ALWAYS);
        c2.setFillWidth(true);
        g.getColumnConstraints().addAll(c1, c2);
        return g;
    }

    private void row(GridPane g, int r, String labelText, javafx.scene.Node ctrl) {
        Label lbl = new Label(labelText);
        lbl.getStyleClass().add("form-label");
        g.add(lbl, 0, r);
        g.add(ctrl, 1, r);
        GridPane.setFillWidth(ctrl, true);
        if (ctrl instanceof Control c) c.setMaxWidth(Double.MAX_VALUE);
    }

    private TextField tf(String value) {
        TextField f = new TextField(value);
        f.setMaxWidth(Double.MAX_VALUE);
        return f;
    }

    private CheckBox cb(String text, boolean sel) {
        CheckBox c = new CheckBox(text);
        c.setSelected(sel);
        return c;
    }

    private Spinner<Integer> spin(int min, int max, int val) {
        Spinner<Integer> s = new Spinner<>(min, max, val);
        s.setEditable(true);
        s.setMaxWidth(Double.MAX_VALUE);
        return s;
    }

    private <T> TableColumn<T,String> tcol(String header, double width, Function<T,String> getter) {
        TableColumn<T,String> col = new TableColumn<>(header);
        col.setCellValueFactory(p -> new SimpleStringProperty(getter.apply(p.getValue())));
        col.setPrefWidth(width);
        return col;
    }

    private static String pct(double v) { return String.format("%.0f%%", v * 100); }

    private void showAlert(String title, String message, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) { launch(args); }
}
